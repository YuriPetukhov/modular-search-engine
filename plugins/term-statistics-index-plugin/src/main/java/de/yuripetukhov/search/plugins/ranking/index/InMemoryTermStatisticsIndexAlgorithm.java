package de.yuripetukhov.search.plugins.ranking.index;

import de.yuripetukhov.search.spi.ranking.TermStatisticsIndexAlgorithm;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Supplier;

public final class InMemoryTermStatisticsIndexAlgorithm
        implements TermStatisticsIndexAlgorithm {

    private final Map<String, Map<String, Integer>> postingsByTerm =
            new HashMap<>();
    private final Map<String, Map<String, Integer>> termsByDocument =
            new HashMap<>();
    private final Map<String, Integer> documentLengths =
            new HashMap<>();

    private long totalDocumentLength;

    private final ReadWriteLock lock =
            new ReentrantReadWriteLock();

    @Override
    public void putDocument(
            String documentId,
            List<String> terms
    ) {
        write(() -> {
            String normalizedDocumentId = normalizeDocumentId(documentId);
            Objects.requireNonNull(terms, "Terms must not be null");

            Map<String, Integer> frequencies = new HashMap<>();

            for (String term : terms) {
                String normalizedTerm = normalizeTerm(term);
                frequencies.merge(normalizedTerm, 1, Integer::sum);
            }

            removeOldDocument(normalizedDocumentId);

            termsByDocument.put(
                    normalizedDocumentId,
                    Map.copyOf(frequencies)
            );
            documentLengths.put(normalizedDocumentId, terms.size());
            totalDocumentLength += terms.size();

            for (Map.Entry<String, Integer> entry : frequencies.entrySet()) {
                postingsByTerm
                        .computeIfAbsent(
                                entry.getKey(),
                                ignored -> new HashMap<>()
                        )
                        .put(normalizedDocumentId, entry.getValue());
            }

        });
    }

    @Override
    public List<String> candidateDocumentIds(
            List<String> terms
    ) {
        return read(() -> {
            Objects.requireNonNull(terms, "Terms must not be null");

            TreeSet<String> result = new TreeSet<>();

            for (String term : terms) {
                Map<String, Integer> posting = postingsByTerm.get(
                        normalizeTerm(term)
                );

                if (posting != null) {
                    result.addAll(posting.keySet());
                }
            }

            return List.copyOf(result);

        });
    }

    @Override
    public int documentCount() {
        return read(() -> {
            return documentLengths.size();

        });
    }

    @Override
    public double averageDocumentLength() {
        return read(() -> {
            if (documentLengths.isEmpty()) {
                return 0.0;
            }

            return (double) totalDocumentLength / documentLengths.size();

        });
    }

    @Override
    public int documentLength(String documentId) {
        return read(() -> {
            return documentLengths.getOrDefault(
                    normalizeDocumentId(documentId),
                    0
            );

        });
    }

    @Override
    public int termFrequency(
            String term,
            String documentId
    ) {
        return read(() -> {
            Map<String, Integer> posting = postingsByTerm.get(
                    normalizeTerm(term)
            );

            if (posting == null) {
                return 0;
            }

            return posting.getOrDefault(
                    normalizeDocumentId(documentId),
                    0
            );

        });
    }

    @Override
    public int documentFrequency(String term) {
        return read(() -> {
            Map<String, Integer> posting = postingsByTerm.get(
                    normalizeTerm(term)
            );

            return posting == null ? 0 : posting.size();

        });
    }

    private void removeOldDocument(String documentId) {
        Map<String, Integer> oldTerms = termsByDocument.remove(documentId);
        Integer oldLength = documentLengths.remove(documentId);

        if (oldLength != null) {
            totalDocumentLength -= oldLength;
        }

        if (oldTerms == null) {
            return;
        }

        for (String term : oldTerms.keySet()) {
            Map<String, Integer> posting = postingsByTerm.get(term);

            if (posting == null) {
                continue;
            }

            posting.remove(documentId);

            if (posting.isEmpty()) {
                postingsByTerm.remove(term);
            }
        }
    }

    private String normalizeDocumentId(String documentId) {
        if (documentId == null || documentId.isBlank()) {
            throw new IllegalArgumentException(
                    "Document ID must not be blank"
            );
        }

        return documentId.trim();
    }

    private String normalizeTerm(String term) {
        if (term == null || term.isBlank()) {
            throw new IllegalArgumentException(
                    "Term must not be blank"
            );
        }

        return term.trim();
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
