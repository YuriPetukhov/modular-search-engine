package de.yuripetukhov.search.plugins.index.hash;

import de.yuripetukhov.search.api.search.SearchMode;
import de.yuripetukhov.search.spi.index.InvertedIndexAlgorithm;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Supplier;

public final class HashInvertedIndexAlgorithm
        implements InvertedIndexAlgorithm {

    private final Map<String, Set<String>> postingsByTerm =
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
                                ignored -> new HashSet<>()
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

            Set<String> result = switch (mode) {
                case AND -> searchAnd(uniqueTerms);
                case OR -> searchOr(uniqueTerms);
            };

            return result.stream().sorted().toList();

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

    private Set<String> searchAnd(Set<String> terms) {
        List<Set<String>> postingLists = postingLists(terms);

        if (postingLists.stream().anyMatch(Objects::isNull)) {
            return Set.of();
        }

        List<Set<String>> smallestFirst = smallestFirst(postingLists);
        Set<String> result = new HashSet<>(smallestFirst.get(0));

        for (int index = 1;
             index < smallestFirst.size() && !result.isEmpty();
             index++) {

            result.retainAll(smallestFirst.get(index));
        }

        return result;
    }

    private Set<String> searchOr(Set<String> terms) {
        Set<String> result = new HashSet<>();

        for (String term : terms) {
            Set<String> posting = postingsByTerm.get(term);

            if (posting != null) {
                result.addAll(posting);
            }
        }

        return result;
    }

    private long countAnd(Set<String> terms) {
        List<Set<String>> postingLists = postingLists(terms);

        if (postingLists.stream().anyMatch(Objects::isNull)) {
            return 0L;
        }

        List<Set<String>> smallestFirst = smallestFirst(postingLists);
        Set<String> candidates = smallestFirst.get(0);
        long count = 0L;

        for (String documentId : candidates) {
            boolean presentInAll = true;

            for (int index = 1;
                 index < smallestFirst.size();
                 index++) {

                if (!smallestFirst.get(index).contains(documentId)) {
                    presentInAll = false;
                    break;
                }
            }

            if (presentInAll) {
                count++;
            }
        }

        return count;
    }

    private long countOr(Set<String> terms) {
        Set<String> matches = new HashSet<>();

        for (String term : terms) {
            Set<String> posting = postingsByTerm.get(term);

            if (posting != null) {
                matches.addAll(posting);
            }
        }

        return matches.size();
    }

    private List<Set<String>> postingLists(Set<String> terms) {
        return terms.stream()
                .map(postingsByTerm::get)
                .toList();
    }

    private List<Set<String>> smallestFirst(
            List<Set<String>> postingLists
    ) {
        return postingLists.stream()
                .sorted(Comparator.comparingInt(Set::size))
                .toList();
    }

    private void removeOldPostings(String documentId) {
        Set<String> oldTerms = termsByDocument.remove(documentId);

        if (oldTerms == null) {
            return;
        }

        for (String oldTerm : oldTerms) {
            Set<String> posting = postingsByTerm.get(oldTerm);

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
