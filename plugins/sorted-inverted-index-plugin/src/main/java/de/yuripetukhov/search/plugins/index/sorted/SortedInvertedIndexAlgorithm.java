package de.yuripetukhov.search.plugins.index.sorted;

import de.yuripetukhov.search.api.search.SearchMode;
import de.yuripetukhov.search.spi.index.InvertedIndexAlgorithm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.NavigableSet;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Supplier;

public final class SortedInvertedIndexAlgorithm
        implements InvertedIndexAlgorithm {

    private static final int LINEAR_OR_MERGE_THRESHOLD = 8;

    private final Map<String, NavigableSet<String>> postingsByTerm =
            new HashMap<>();

    private final Map<String, Set<String>> termsByDocument =
            new HashMap<>();

    private final ReadWriteLock lock =
            new ReentrantReadWriteLock();

    @Override
    public void putDocument(
            String documentId,
            List<String> terms
    ) {
        write(() -> {
            String normalizedDocumentId = requireDocumentId(documentId);
            Objects.requireNonNull(terms, "Terms must not be null");

            removeOldPostings(normalizedDocumentId);
            Set<String> uniqueTerms = normalizedTerms(terms);

            termsByDocument.put(
                    normalizedDocumentId,
                    Set.copyOf(uniqueTerms)
            );

            for (String term : uniqueTerms) {
                postingsByTerm
                        .computeIfAbsent(
                                term,
                                ignored -> new TreeSet<>()
                        )
                        .add(normalizedDocumentId);
            }

        });
    }

    @Override
    public List<String> search(
            List<String> terms,
            SearchMode mode
    ) {
        return read(() -> {
            Objects.requireNonNull(terms, "Terms must not be null");
            Objects.requireNonNull(mode, "Search mode must not be null");

            Set<String> uniqueTerms = normalizedTerms(terms);

            if (uniqueTerms.isEmpty()) {
                return List.of();
            }

            return switch (mode) {
                case AND -> searchAnd(uniqueTerms);
                case OR -> searchOr(uniqueTerms);
            };

        });
    }

    @Override
    public long countMatches(
            List<String> terms,
            SearchMode mode
    ) {
        return read(() -> {
            Objects.requireNonNull(terms, "Terms must not be null");
            Objects.requireNonNull(mode, "Search mode must not be null");

            Set<String> uniqueTerms = normalizedTerms(terms);

            if (uniqueTerms.isEmpty()) {
                return 0L;
            }

            return switch (mode) {
                case AND -> countAnd(uniqueTerms);
                case OR -> countOr(uniqueTerms);
            };

        });
    }

    @Override
    public int documentCount() {
        return read(() -> {
            return termsByDocument.size();

        });
    }

    private List<String> searchAnd(Set<String> terms) {
        List<NavigableSet<String>> postingLists = postingLists(terms);

        if (containsMissingPosting(postingLists)) {
            return List.of();
        }

        List<NavigableSet<String>> smallestFirst =
                smallestFirst(postingLists);

        List<String> result = new ArrayList<>(smallestFirst.get(0));

        for (int index = 1;
             index < smallestFirst.size() && !result.isEmpty();
             index++) {

            result = intersectSorted(
                    result,
                    new ArrayList<>(smallestFirst.get(index))
            );
        }

        return List.copyOf(result);
    }

    private List<String> searchOr(Set<String> terms) {
        List<String> result = List.of();

        for (String term : terms) {
            NavigableSet<String> posting = postingsByTerm.get(term);

            if (posting != null) {
                result = unionSorted(
                        result,
                        new ArrayList<>(posting)
                );
            }
        }

        return List.copyOf(result);
    }

    private long countAnd(Set<String> terms) {
        List<NavigableSet<String>> postingLists = postingLists(terms);

        if (containsMissingPosting(postingLists)) {
            return 0L;
        }

        List<NavigableSet<String>> smallestFirst =
                smallestFirst(postingLists);

        if (smallestFirst.size() == 1) {
            return smallestFirst.get(0).size();
        }

        List<PostingCursor> cursors = createCursors(smallestFirst);
        PostingCursor anchor = cursors.get(0);
        long count = 0L;

        while (anchor.hasValue()) {
            String candidate = anchor.value();
            String nextCandidate = candidate;
            boolean allMatch = true;

            for (int index = 1; index < cursors.size(); index++) {
                PostingCursor cursor = cursors.get(index);
                cursor.advanceWhileLessThan(candidate);

                if (!cursor.hasValue()) {
                    return count;
                }

                if (!cursor.value().equals(candidate)) {
                    allMatch = false;

                    if (cursor.value().compareTo(nextCandidate) > 0) {
                        nextCandidate = cursor.value();
                    }
                }
            }

            if (allMatch) {
                count++;
                anchor.advance();
            } else {
                anchor.advanceWhileLessThan(nextCandidate);
            }
        }

        return count;
    }

    private long countOr(Set<String> terms) {
        List<NavigableSet<String>> postingLists = new ArrayList<>();

        for (String term : terms) {
            NavigableSet<String> posting = postingsByTerm.get(term);

            if (posting != null && !posting.isEmpty()) {
                postingLists.add(posting);
            }
        }

        if (postingLists.isEmpty()) {
            return 0L;
        }

        if (postingLists.size() == 1) {
            return postingLists.get(0).size();
        }

        List<PostingCursor> cursors = createCursors(postingLists);

        if (cursors.size() <= LINEAR_OR_MERGE_THRESHOLD) {
            return countOrLinear(cursors);
        }

        return countOrWithHeap(cursors);
    }

    private long countOrLinear(List<PostingCursor> cursors) {
        long count = 0L;

        while (true) {
            String minimum = null;

            for (PostingCursor cursor : cursors) {
                if (!cursor.hasValue()) {
                    continue;
                }

                if (minimum == null
                        || cursor.value().compareTo(minimum) < 0) {
                    minimum = cursor.value();
                }
            }

            if (minimum == null) {
                return count;
            }

            count++;

            for (PostingCursor cursor : cursors) {
                if (cursor.hasValue()
                        && cursor.value().equals(minimum)) {
                    cursor.advance();
                }
            }
        }
    }

    private long countOrWithHeap(List<PostingCursor> cursors) {
        PriorityQueue<PostingCursor> queue =
                new PriorityQueue<>(
                        Comparator.comparing(PostingCursor::value)
                );

        queue.addAll(cursors);
        long count = 0L;

        while (!queue.isEmpty()) {
            String currentValue = queue.peek().value();
            count++;

            do {
                PostingCursor cursor = queue.remove();
                cursor.advance();

                if (cursor.hasValue()) {
                    queue.add(cursor);
                }
            } while (!queue.isEmpty()
                    && queue.peek().value().equals(currentValue));
        }

        return count;
    }

    private List<PostingCursor> createCursors(
            List<NavigableSet<String>> postingLists
    ) {
        List<PostingCursor> cursors = new ArrayList<>(
                postingLists.size()
        );

        for (NavigableSet<String> posting : postingLists) {
            cursors.add(new PostingCursor(posting.iterator()));
        }

        return cursors;
    }

    private boolean containsMissingPosting(
            List<NavigableSet<String>> postingLists
    ) {
        for (NavigableSet<String> posting : postingLists) {
            if (posting == null) {
                return true;
            }
        }

        return false;
    }

    private List<NavigableSet<String>> postingLists(
            Set<String> terms
    ) {
        List<NavigableSet<String>> postingLists =
                new ArrayList<>(terms.size());

        for (String term : terms) {
            postingLists.add(postingsByTerm.get(term));
        }

        return postingLists;
    }

    private List<NavigableSet<String>> smallestFirst(
            List<NavigableSet<String>> postingLists
    ) {
        List<NavigableSet<String>> result =
                new ArrayList<>(postingLists);

        result.sort(Comparator.comparingInt(Set::size));
        return result;
    }

    private List<String> intersectSorted(
            List<String> left,
            List<String> right
    ) {
        List<String> intersection = new ArrayList<>(
                Math.min(left.size(), right.size())
        );

        int leftIndex = 0;
        int rightIndex = 0;

        while (leftIndex < left.size()
                && rightIndex < right.size()) {

            String leftDocumentId = left.get(leftIndex);
            String rightDocumentId = right.get(rightIndex);
            int comparison = leftDocumentId.compareTo(rightDocumentId);

            if (comparison == 0) {
                intersection.add(leftDocumentId);
                leftIndex++;
                rightIndex++;
            } else if (comparison < 0) {
                leftIndex++;
            } else {
                rightIndex++;
            }
        }

        return intersection;
    }

    private List<String> unionSorted(
            List<String> left,
            List<String> right
    ) {
        List<String> union = new ArrayList<>(
                left.size() + right.size()
        );

        int leftIndex = 0;
        int rightIndex = 0;

        while (leftIndex < left.size()
                && rightIndex < right.size()) {

            String leftDocumentId = left.get(leftIndex);
            String rightDocumentId = right.get(rightIndex);
            int comparison = leftDocumentId.compareTo(rightDocumentId);

            if (comparison == 0) {
                union.add(leftDocumentId);
                leftIndex++;
                rightIndex++;
            } else if (comparison < 0) {
                union.add(leftDocumentId);
                leftIndex++;
            } else {
                union.add(rightDocumentId);
                rightIndex++;
            }
        }

        while (leftIndex < left.size()) {
            union.add(left.get(leftIndex++));
        }

        while (rightIndex < right.size()) {
            union.add(right.get(rightIndex++));
        }

        return union;
    }

    private void removeOldPostings(String documentId) {
        Set<String> oldTerms = termsByDocument.remove(documentId);

        if (oldTerms == null) {
            return;
        }

        for (String oldTerm : oldTerms) {
            NavigableSet<String> posting = postingsByTerm.get(oldTerm);

            if (posting == null) {
                continue;
            }

            posting.remove(documentId);

            if (posting.isEmpty()) {
                postingsByTerm.remove(oldTerm);
            }
        }
    }

    private Set<String> normalizedTerms(List<String> terms) {
        Set<String> uniqueTerms = new LinkedHashSet<>();

        for (String term : terms) {
            if (term != null && !term.isBlank()) {
                uniqueTerms.add(term.trim());
            }
        }

        return uniqueTerms;
    }

    private String requireDocumentId(String documentId) {
        if (documentId == null || documentId.isBlank()) {
            throw new IllegalArgumentException(
                    "Document ID must not be blank"
            );
        }

        return documentId.trim();
    }

    private static final class PostingCursor {

        private final Iterator<String> iterator;
        private String value;

        private PostingCursor(Iterator<String> iterator) {
            this.iterator = Objects.requireNonNull(
                    iterator,
                    "Posting iterator must not be null"
            );
            advance();
        }

        private boolean hasValue() {
            return value != null;
        }

        private String value() {
            return value;
        }

        private void advance() {
            value = iterator.hasNext()
                    ? iterator.next()
                    : null;
        }

        private void advanceWhileLessThan(String target) {
            while (hasValue() && value.compareTo(target) < 0) {
                advance();
            }
        }
    }
    private <T> T read(Supplier<? extends T> action) {
        Lock readLock = lock.readLock();
        readLock.lock();

        try {
            return action.get();
        } finally {
            readLock.unlock();
        }
    }

    private void write(Runnable action) {
        Lock writeLock = lock.writeLock();
        writeLock.lock();

        try {
            action.run();
        } finally {
            writeLock.unlock();
        }
    }
}
