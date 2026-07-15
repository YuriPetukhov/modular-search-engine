package de.yuripetukhov.search.comparison.lucene;

import de.yuripetukhov.search.comparison.lucene.ComparisonModels.ComparisonDataset;
import de.yuripetukhov.search.comparison.lucene.ComparisonModels.IndexedDocument;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

final class ComparisonDatasetFactory {

    private static final int VOCABULARY_SIZE = 1_000;
    private static final int HOT_VOCABULARY_SIZE = 50;
    private static final int TERMS_PER_DOCUMENT = 30;
    private static final int HOT_TERMS_PER_DOCUMENT = 5;
    private static final int TERMS_PER_QUERY = 3;
    private static final long RANDOM_SEED = 42L;

    ComparisonDataset create(
            int documentCount,
            int queryCount
    ) {
        Random random = new Random(RANDOM_SEED);
        List<String> vocabulary = createVocabulary();
        List<IndexedDocument> documents = createDocuments(
                documentCount,
                vocabulary,
                random
        );
        List<List<String>> queries = createQueries(
                queryCount,
                vocabulary,
                random
        );

        return new ComparisonDataset(
                List.copyOf(documents),
                List.copyOf(queries),
                TERMS_PER_DOCUMENT,
                TERMS_PER_QUERY
        );
    }

    private List<IndexedDocument> createDocuments(
            int documentCount,
            List<String> vocabulary,
            Random random
    ) {
        List<IndexedDocument> documents = new ArrayList<>();

        for (int documentIndex = 0;
             documentIndex < documentCount;
             documentIndex++) {

            Set<String> terms = new LinkedHashSet<>();

            while (terms.size() < HOT_TERMS_PER_DOCUMENT) {
                terms.add(vocabulary.get(
                        random.nextInt(HOT_VOCABULARY_SIZE)
                ));
            }

            while (terms.size() < TERMS_PER_DOCUMENT) {
                terms.add(vocabulary.get(
                        random.nextInt(vocabulary.size())
                ));
            }

            documents.add(
                    new IndexedDocument(
                            "d" + String.format(
                                    Locale.ROOT,
                                    "%06d",
                                    documentIndex
                            ),
                            List.copyOf(terms)
                    )
            );
        }

        return documents;
    }

    private List<List<String>> createQueries(
            int queryCount,
            List<String> vocabulary,
            Random random
    ) {
        List<List<String>> queries = new ArrayList<>();

        for (int queryIndex = 0;
             queryIndex < queryCount;
             queryIndex++) {

            Set<String> terms = new LinkedHashSet<>();

            while (terms.size() < TERMS_PER_QUERY) {
                terms.add(vocabulary.get(
                        random.nextInt(HOT_VOCABULARY_SIZE)
                ));
            }

            queries.add(List.copyOf(terms));
        }

        return queries;
    }

    private List<String> createVocabulary() {
        List<String> vocabulary = new ArrayList<>();

        for (int index = 0; index < VOCABULARY_SIZE; index++) {
            vocabulary.add(
                    "term" + String.format(
                            Locale.ROOT,
                            "%04d",
                            index
                    )
            );
        }

        return Collections.unmodifiableList(vocabulary);
    }
}
