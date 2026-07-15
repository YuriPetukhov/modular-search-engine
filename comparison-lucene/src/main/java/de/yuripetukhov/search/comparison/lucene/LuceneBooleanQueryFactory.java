package de.yuripetukhov.search.comparison.lucene;

import de.yuripetukhov.search.api.search.SearchMode;
import org.apache.lucene.index.Term;
import org.apache.lucene.search.BooleanClause;
import org.apache.lucene.search.BooleanQuery;
import org.apache.lucene.search.ConstantScoreQuery;
import org.apache.lucene.search.Query;
import org.apache.lucene.search.TermQuery;

import java.util.Objects;
import java.util.Set;

final class LuceneBooleanQueryFactory {

    private final String termField;

    LuceneBooleanQueryFactory(String termField) {
        this.termField = Objects.requireNonNull(
                termField,
                "Term field must not be null"
        );
    }

    Query create(
            Set<String> terms,
            SearchMode mode
    ) {
        Objects.requireNonNull(terms, "Terms must not be null");
        Objects.requireNonNull(mode, "Search mode must not be null");

        BooleanQuery.Builder builder = new BooleanQuery.Builder();
        BooleanClause.Occur occurrence = occurrenceFor(mode);

        for (String term : terms) {
            builder.add(
                    new TermQuery(new Term(termField, term)),
                    occurrence
            );
        }

        if (mode == SearchMode.OR) {
            builder.setMinimumNumberShouldMatch(1);
        }

        return new ConstantScoreQuery(builder.build());
    }

    private BooleanClause.Occur occurrenceFor(SearchMode mode) {
        return switch (mode) {
            case AND -> BooleanClause.Occur.MUST;
            case OR -> BooleanClause.Occur.SHOULD;
        };
    }
}
