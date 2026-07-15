package de.yuripetukhov.search.api.statistics;


public record CorpusTermStat(String term, long count) {

    public CorpusTermStat {
        if (term == null || term.isBlank()) {
            throw new IllegalArgumentException(
                    "Corpus statistics term must not be blank"
            );
        }
        if (count < 0) {
            throw new IllegalArgumentException(
                    "Term count must not be negative"
            );
        }
        term = term.trim();
    }
}
