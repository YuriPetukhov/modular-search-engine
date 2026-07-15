package de.yuripetukhov.search.plugins.similarity;

import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.similarity.DocumentSimilarityScore;
import de.yuripetukhov.search.spi.similarity.DocumentSimilarityAlgorithm;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

final class JaccardTokenSimilarityAlgorithm
        implements DocumentSimilarityAlgorithm {

    @Override
    public DocumentSimilarityScore compare(
            Document first,
            Document second
    ) {
        Objects.requireNonNull(first, "First document must not be null");
        Objects.requireNonNull(second, "Second document must not be null");

        Set<String> firstTerms = new HashSet<>(TextTokens.tokens(first.text()));
        Set<String> secondTerms = new HashSet<>(TextTokens.tokens(second.text()));

        if (firstTerms.isEmpty() && secondTerms.isEmpty()) {
            return new DocumentSimilarityScore(1.0, "jaccard=1.000000");
        }

        Set<String> intersection = new HashSet<>(firstTerms);
        intersection.retainAll(secondTerms);

        Set<String> union = new HashSet<>(firstTerms);
        union.addAll(secondTerms);

        double score = union.isEmpty()
                ? 0.0
                : (double) intersection.size() / union.size();

        return new DocumentSimilarityScore(
                score,
                "intersection=" + intersection.size()
                        + ", union=" + union.size()
        );
    }
}
