package de.yuripetukhov.search.plugins.search.service;

import de.yuripetukhov.search.api.indexing.AnalyzedDocument;
import de.yuripetukhov.search.api.indexing.AnalyzedDocumentSegment;
import de.yuripetukhov.search.api.indexing.BatchAnalysisResult;
import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.search.SearchMode;
import de.yuripetukhov.search.api.storage.SearchStateSnapshot;
import de.yuripetukhov.search.plugins.index.hash.HashInvertedIndexAlgorithm;
import de.yuripetukhov.search.plugins.ranking.bm25.Bm25RankingAlgorithm;
import de.yuripetukhov.search.plugins.ranking.index.InMemoryTermStatisticsIndexAlgorithm;
import de.yuripetukhov.search.plugins.topk.sort.FullSortTopKAlgorithm;
import de.yuripetukhov.search.runtime.MapComponentBindings;
import de.yuripetukhov.search.runtime.MapRuntimeSettings;
import de.yuripetukhov.search.runtime.RuntimeBindingKeys;
import de.yuripetukhov.search.runtime.RuntimeComponents;
import de.yuripetukhov.search.runtime.RuntimeSettingKeys;
import de.yuripetukhov.search.spi.analysis.TextAnalysisService;
import de.yuripetukhov.search.spi.indexing.BatchIndexingAlgorithm;
import de.yuripetukhov.search.spi.plugin.PluginComponentFactory;
import de.yuripetukhov.search.spi.plugin.PluginComponentResolver;
import de.yuripetukhov.search.spi.plugin.PluginRegistrar;
import de.yuripetukhov.search.spi.search.SearchService;
import de.yuripetukhov.search.spi.storage.SearchStateStore;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class BasicSearchServicePluginTest {

    @Test
    void wiresSearchServiceThatIndexesAndSearches() {
        CapturingRegistrar registrar = new CapturingRegistrar();
        new BasicSearchServicePlugin().register(registrar);

        assertEquals(SearchService.class, registrar.contract);
        assertEquals("basic-search", registrar.componentId);

        PluginComponentFactory<SearchService> factory =
                (PluginComponentFactory<SearchService>) registrar.factory;

        SearchService searchService = factory.create(
                new TestResolver()
        );

        searchService.index(new Document("d1", "java search engine"));

        assertEquals(1, searchService.documents().size());
        assertFalse(
                searchService.search("java", SearchMode.AND)
                        .hits()
                        .isEmpty()
        );
    }

    private static final class CapturingRegistrar implements PluginRegistrar {

        private Class<?> contract;
        private String componentId;
        private PluginComponentFactory<?> factory;

        @Override
        public <T> void register(
                Class<T> contract,
                String componentId,
                PluginComponentFactory<? extends T> factory
        ) {
            this.contract = contract;
            this.componentId = componentId;
            this.factory = factory;
        }
    }

    private static final class TestResolver implements PluginComponentResolver {

        private final Map<String, Object> components = new HashMap<>();

        private TestResolver() {
            components.put(
                    RuntimeComponents.COMPONENT_BINDINGS_ID,
                    new MapComponentBindings(Map.of(
                            RuntimeBindingKeys.TEXT_ANALYSIS_SERVICE,
                            "analysis",
                            RuntimeBindingKeys.BATCH_INDEXING_ALGORITHM,
                            "batch",
                            RuntimeBindingKeys.INVERTED_INDEX_ALGORITHM,
                            "index",
                            RuntimeBindingKeys.TERM_STATISTICS_INDEX_ALGORITHM,
                            "stats",
                            RuntimeBindingKeys.RANKING_ALGORITHM,
                            "ranking",
                            RuntimeBindingKeys.TOP_K_ALGORITHM,
                            "topk",
                            RuntimeBindingKeys.SEARCH_STATE_STORE,
                            "store"
                    ))
            );
            components.put(
                    RuntimeComponents.RUNTIME_SETTINGS_ID,
                    new MapRuntimeSettings(Map.of(
                            RuntimeSettingKeys.STORAGE_LOAD_ON_START,
                            "false",
                            RuntimeSettingKeys.STORAGE_AUTO_SAVE,
                            "false"
                    ))
            );
            components.put("analysis", simpleTextAnalysisService());
            components.put("batch", simpleBatchIndexer());
            components.put("index", new HashInvertedIndexAlgorithm());
            components.put("stats", new InMemoryTermStatisticsIndexAlgorithm());
            components.put("ranking", new Bm25RankingAlgorithm());
            components.put("topk", new FullSortTopKAlgorithm());
            components.put("store", emptyStateStore());
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> T resolve(Class<T> contract, String componentId) {
            Object component = components.get(componentId);

            if (component == null) {
                throw new IllegalStateException(
                        "Missing component: " + componentId
                );
            }

            return (T) component;
        }

        private static TextAnalysisService simpleTextAnalysisService() {
            return text -> new de.yuripetukhov.search.api.analysis.TextAnalysisResult(
                    text,
                    List.of(text.toLowerCase().split("\\s+"))
            );
        }

        private static BatchIndexingAlgorithm simpleBatchIndexer() {
            return (documents, textAnalysisService, parallelism) -> {
                List<AnalyzedDocument> analyzed = new ArrayList<>();

                for (int index = 0; index < documents.size(); index++) {
                    Document document = documents.get(index);
                    analyzed.add(new AnalyzedDocument(
                            index,
                            document,
                            textAnalysisService.analyze(document.text())
                                    .tokens()
                    ));
                }

                return new BatchAnalysisResult(
                        List.of(new AnalyzedDocumentSegment(0, analyzed)),
                        parallelism,
                        1,
                        0L
                );
            };
        }

        private static SearchStateStore emptyStateStore() {
            return new SearchStateStore() {
                @Override
                public SearchStateSnapshot load() {
                    return SearchStateSnapshot.empty();
                }

                @Override
                public void save(SearchStateSnapshot snapshot) {
                }

                @Override
                public String location() {
                    return "memory";
                }
            };
        }
    }
}
