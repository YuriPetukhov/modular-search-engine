package de.yuripetukhov.search.plugins.similarity;

import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.similarity.DocumentSimilarityScore;
import de.yuripetukhov.search.spi.similarity.DocumentSimilarityAlgorithm;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

final class SimHashDocumentSimilarityAlgorithm
        implements DocumentSimilarityAlgorithm {

    private static final int BITS = Long.SIZE;
    private static final long FNV_OFFSET_BASIS = 0xcbf29ce484222325L;
    private static final long FNV_PRIME = 0x100000001b3L;

    @Override
    public DocumentSimilarityScore compare(
            Document first,
            Document second
    ) {
        Objects.requireNonNull(first, "First document must not be null");
        Objects.requireNonNull(second, "Second document must not be null");

        long firstSignature = simHash(first.text());
        long secondSignature = simHash(second.text());
        int distance = Long.bitCount(firstSignature ^ secondSignature);
        double score = 1.0 - ((double) distance / BITS);

        return new DocumentSimilarityScore(
                score,
                "hamming=" + distance
                        + ", bits=" + BITS
                        + ", sig1=" + hex(firstSignature)
                        + ", sig2=" + hex(secondSignature)
        );
    }

    private long simHash(String text) {
        List<String> tokens = TextTokens.tokens(text);

        if (tokens.isEmpty()) {
            return 0L;
        }

        Map<String, Integer> frequencies = new LinkedHashMap<>();
        for (String token : tokens) {
            frequencies.merge(token, 1, Integer::sum);
        }

        int[] vector = new int[BITS];
        for (Map.Entry<String, Integer> entry : frequencies.entrySet()) {
            long hash = hash64(entry.getKey());
            int weight = entry.getValue();

            for (int bit = 0; bit < BITS; bit++) {
                long mask = 1L << bit;
                vector[bit] += (hash & mask) == 0L ? -weight : weight;
            }
        }

        long signature = 0L;
        for (int bit = 0; bit < BITS; bit++) {
            if (vector[bit] >= 0) {
                signature |= 1L << bit;
            }
        }

        return signature;
    }

    private long hash64(String value) {
        long hash = FNV_OFFSET_BASIS;
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);

        for (byte item : bytes) {
            hash ^= Byte.toUnsignedInt(item);
            hash *= FNV_PRIME;
        }

        return hash;
    }

    private String hex(long value) {
        return String.format("%016x", value);
    }
}
