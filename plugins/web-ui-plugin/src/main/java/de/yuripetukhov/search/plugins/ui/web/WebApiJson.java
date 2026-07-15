package de.yuripetukhov.search.plugins.ui.web;

import de.yuripetukhov.search.api.indexing.BatchIndexingReport;
import de.yuripetukhov.search.api.context.ContextSearchComparisonResponse;
import de.yuripetukhov.search.api.context.ContextSearchHit;
import de.yuripetukhov.search.api.context.ContextSearchResponse;
import de.yuripetukhov.search.api.exact.ExactSearchComparisonResponse;
import de.yuripetukhov.search.api.exact.ExactSearchHit;
import de.yuripetukhov.search.api.exact.ExactSearchResponse;
import de.yuripetukhov.search.api.pattern.MultiPatternSearchComparisonResponse;
import de.yuripetukhov.search.api.pattern.MultiPatternSearchHit;
import de.yuripetukhov.search.api.pattern.MultiPatternSearchResponse;
import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.search.RankedSearchHit;
import de.yuripetukhov.search.api.search.RankedSearchResponse;
import de.yuripetukhov.search.api.search.SearchHit;
import de.yuripetukhov.search.api.search.SearchResponse;
import de.yuripetukhov.search.api.similarity.SimilarDocumentHit;
import de.yuripetukhov.search.api.similarity.SimilaritySearchComparisonResponse;
import de.yuripetukhov.search.api.similarity.SimilaritySearchResponse;
import de.yuripetukhov.search.api.statistics.CorpusStatisticsComparisonResponse;
import de.yuripetukhov.search.api.statistics.CorpusStatisticsResponse;
import de.yuripetukhov.search.api.statistics.CorpusTermStat;
import de.yuripetukhov.search.api.vector.VectorSearchComparisonResponse;
import de.yuripetukhov.search.api.vector.VectorSearchHit;
import de.yuripetukhov.search.api.vector.VectorSearchResponse;
import de.yuripetukhov.search.api.source.SourceDescriptor;
import de.yuripetukhov.search.api.source.SourceScanError;
import de.yuripetukhov.search.api.source.SourceSyncReport;
import de.yuripetukhov.search.api.storage.SearchStorageReport;
import de.yuripetukhov.search.plugin.management.api.ComponentInfo;
import de.yuripetukhov.search.plugin.management.api.PluginInfo;
import de.yuripetukhov.search.plugins.ui.web.task.BenchmarkDemoSnapshot;
import de.yuripetukhov.search.plugins.ui.web.task.DemoTaskDefinition;
import de.yuripetukhov.search.plugins.ui.web.task.DemoTaskSnapshot;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

final class WebApiJson {

    private static final int SNIPPET_LENGTH = 220;
    private static final int SNIPPET_CONTEXT_BEFORE = 60;
    private static final int DOCUMENT_PREVIEW_LENGTH = 260;
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private WebApiJson() {
    }

    static String status(
            int documentCount,
            int pluginCount,
            Map<String, String> bindings,
            Map<String, String> settings,
            boolean developmentTasksEnabled,
            String baseUrl
    ) {
        return "{"
                + "\"documentCount\":" + documentCount + ","
                + "\"pluginCount\":" + pluginCount + ","
                + "\"bindings\":" + JsonText.stringMap(bindings) + ","
                + "\"settings\":" + JsonText.stringMap(settings) + ","
                + "\"developmentTasksEnabled\":"
                + developmentTasksEnabled + ","
                + "\"baseUrl\":" + JsonText.quote(baseUrl)
                + "}";
    }

    static String plugins(List<PluginInfo> plugins) {
        return JsonText.array(plugins, WebApiJson::plugin);
    }

    private static String plugin(PluginInfo plugin) {
        return "{"
                + "\"id\":" + JsonText.quote(plugin.id()) + ","
                + "\"version\":" + JsonText.quote(plugin.version()) + ","
                + "\"mainClass\":" + JsonText.quote(plugin.mainClass()) + ","
                + "\"jarPath\":" + JsonText.quote(plugin.jarPath().toString()) + ","
                + "\"requires\":"
                + JsonText.arrayOfStrings(plugin.requiredPluginIds()) + ","
                + "\"components\":"
                + JsonText.array(plugin.components(), WebApiJson::component)
                + "}";
    }

    private static String component(ComponentInfo component) {
        return "{"
                + "\"contract\":"
                + JsonText.quote(component.contractName()) + ","
                + "\"id\":"
                + JsonText.quote(component.componentId())
                + "}";
    }


    static String sources(
            List<SourceDescriptor> sources,
            Map<String, SourceSyncReport> reports
    ) {
        return JsonText.array(
                sources,
                source -> source(source, reports.get(source.sourceId()))
        );
    }

    private static String source(
            SourceDescriptor source,
            SourceSyncReport report
    ) {
        return "{"
                + "\"sourceId\":"
                + JsonText.quote(source.sourceId()) + ","
                + "\"typeId\":"
                + JsonText.quote(source.typeId()) + ","
                + "\"properties\":"
                + JsonText.stringMap(displayProperties(source.properties()))
                + ",\"lastReport\":"
                + (report == null ? "null" : sourceReportJson(report))
                + "}";
    }

    static String sourceSyncReport(SourceSyncReport report) {
        return sourceReportJson(report);
    }

    static String sourceSyncFailure(
            String message,
            SourceSyncReport report
    ) {
        return "{"
                + "\"error\":" + JsonText.quote(message) + ","
                + "\"report\":" + sourceReportJson(report)
                + "}";
    }

    private static String sourceReportJson(SourceSyncReport report) {
        return "{"
                + "\"sourceId\":"
                + JsonText.quote(report.sourceId()) + ","
                + "\"successful\":" + report.successful() + ","
                + "\"scannedCount\":"
                + report.scannedCount() + ","
                + "\"indexedCount\":"
                + report.indexedCount() + ","
                + "\"skippedCount\":"
                + report.skippedCount() + ","
                + "\"failedCount\":"
                + report.failedCount() + ","
                + "\"batchCount\":"
                + report.batchCount() + ","
                + "\"analysisMillis\":"
                + decimal(report.analysisMillis()) + ","
                + "\"mergeMillis\":"
                + decimal(report.mergeMillis()) + ","
                + "\"saveMillis\":"
                + decimal(report.saveMillis()) + ","
                + "\"totalMillis\":"
                + decimal(report.totalMillis()) + ","
                + "\"errors\":"
                + JsonText.array(
                        report.errors(),
                        WebApiJson::sourceError
                )
                + "}";
    }

    private static String sourceError(SourceScanError error) {
        return "{"
                + "\"itemReference\":"
                + JsonText.quote(error.itemReference()) + ","
                + "\"message\":"
                + JsonText.quote(error.message())
                + "}";
    }

    private static Map<String, String> displayProperties(
            Map<String, String> properties
    ) {
        Map<String, String> result = new LinkedHashMap<>();

        for (Map.Entry<String, String> entry : properties.entrySet()) {
            result.put(
                    entry.getKey(),
                    isSensitive(entry.getKey())
                            ? "********"
                            : entry.getValue()
            );
        }

        return result;
    }

    private static boolean isSensitive(String key) {
        String normalized = key.toLowerCase(Locale.ROOT);
        return normalized.contains("password")
                || normalized.contains("secret")
                || normalized.contains("token")
                || normalized.contains("api-key")
                || normalized.contains("access-key");
    }

    static String documents(
            int total,
            int offset,
            int limit,
            List<Document> documents
    ) {
        return "{"
                + "\"total\":" + total + ","
                + "\"offset\":" + offset + ","
                + "\"limit\":" + limit + ","
                + "\"documents\":"
                + JsonText.array(documents, WebApiJson::document)
                + "}";
    }

    private static String document(Document document) {
        return compactDocument(document);
    }

    private static String compactDocument(Document document) {
        return "{"
                + "\"id\":" + JsonText.quote(document.id()) + ","
                + "\"title\":" + JsonText.quote(document.title()) + ","
                + "\"uri\":"
                + (document.uri() == null
                        ? "null"
                        : JsonText.quote(document.uri().toString())) + ","
                + "\"textPreview\":"
                + JsonText.quote(documentPreview(document.text())) + ","
                + "\"textLength\":" + document.text().length()
                + "}";
    }

    private static String documentPreview(String text) {
        String normalized = WHITESPACE.matcher(text).replaceAll(" ").trim();

        if (normalized.length() <= DOCUMENT_PREVIEW_LENGTH) {
            return normalized;
        }

        int end = moveToWordEnd(normalized, DOCUMENT_PREVIEW_LENGTH);
        if (end <= 0 || end > normalized.length()) {
            end = DOCUMENT_PREVIEW_LENGTH;
        }

        return normalized.substring(0, end).trim() + "…";
    }

    private static String searchDocument(
            Document document,
            List<String> terms
    ) {
        return "{"
                + "\"id\":" + JsonText.quote(document.id()) + ","
                + "\"text\":" + JsonText.quote(document.text()) + ","
                + "\"title\":" + JsonText.quote(document.title()) + ","
                + "\"uri\":"
                + (document.uri() == null
                        ? "null"
                        : JsonText.quote(document.uri().toString())) + ","
                + "\"snippet\":"
                + JsonText.quote(snippet(document, terms))
                + "}";
    }

    static String booleanSearch(SearchResponse response) {
        return "{"
                + "\"query\":" + JsonText.quote(response.query()) + ","
                + "\"mode\":" + JsonText.quote(response.mode().name()) + ","
                + "\"terms\":" + JsonText.arrayOfStrings(response.terms()) + ","
                + "\"hitCount\":" + response.hitCount() + ","
                + "\"hits\":"
                + JsonText.array(
                        response.hits(),
                        hit -> searchHit(hit, response.terms())
                )
                + "}";
    }

    private static String searchHit(
            SearchHit hit,
            List<String> terms
    ) {
        return searchDocument(hit.document(), terms);
    }

    static String rankedSearch(RankedSearchResponse response) {
        return "{"
                + "\"query\":" + JsonText.quote(response.query()) + ","
                + "\"terms\":" + JsonText.arrayOfStrings(response.terms()) + ","
                + "\"limit\":" + response.limit() + ","
                + "\"hitCount\":" + response.hitCount() + ","
                + "\"hits\":"
                + JsonText.array(
                        response.hits(),
                        hit -> rankedHit(hit, response.terms())
                )
                + "}";
    }

    private static String rankedHit(
            RankedSearchHit hit,
            List<String> terms
    ) {
        return "{"
                + "\"document\":"
                + searchDocument(hit.document(), terms) + ","
                + "\"score\":"
                + String.format(Locale.ROOT, "%.9f", hit.score())
                + "}";
    }

    private static String snippet(
            Document document,
            List<String> terms
    ) {
        String content = snippetContent(document);
        String normalized = WHITESPACE.matcher(content).replaceAll(" ").trim();

        if (normalized.length() <= SNIPPET_LENGTH) {
            return normalized;
        }

        String lower = normalized.toLowerCase(Locale.ROOT);
        int match = firstMatch(lower, terms);
        int start = match < 0
                ? 0
                : Math.max(0, match - SNIPPET_CONTEXT_BEFORE);
        int end = Math.min(
                normalized.length(),
                start + SNIPPET_LENGTH
        );

        if (end - start < SNIPPET_LENGTH) {
            start = Math.max(0, end - SNIPPET_LENGTH);
        }

        start = moveToWordStart(normalized, start);
        end = moveToWordEnd(normalized, end);

        String excerpt = normalized.substring(start, end).trim();
        return (start > 0 ? "…" : "")
                + excerpt
                + (end < normalized.length() ? "…" : "");
    }

    private static String snippetContent(Document document) {
        if (document.title().isBlank()) {
            return document.text();
        }

        String titlePrefix = document.title() + "\n";
        return document.text().startsWith(titlePrefix)
                ? document.text().substring(titlePrefix.length())
                : document.text();
    }

    private static int firstMatch(
            String lowerText,
            List<String> terms
    ) {
        int first = -1;

        for (String term : terms) {
            if (term == null || term.isBlank()) {
                continue;
            }

            int index = lowerText.indexOf(
                    term.toLowerCase(Locale.ROOT)
            );

            if (index >= 0 && (first < 0 || index < first)) {
                first = index;
            }
        }

        return first;
    }

    private static int moveToWordStart(
            String text,
            int start
    ) {
        if (start <= 0 || start >= text.length()) {
            return start;
        }

        int boundary = text.indexOf(' ', start);
        return boundary < 0 ? start : boundary + 1;
    }

    private static int moveToWordEnd(
            String text,
            int end
    ) {
        if (end >= text.length()) {
            return text.length();
        }

        int boundary = text.lastIndexOf(' ', end);
        return boundary <= 0 ? end : boundary;
    }


    static String exactSearch(ExactSearchResponse response) {
        return exactSearchJson(response);
    }

    static String exactSearchComparison(
            ExactSearchComparisonResponse response
    ) {
        return "{"
                + "\"query\":" + JsonText.quote(response.query()) + ","
                + "\"caseSensitive\":" + response.caseSensitive() + ","
                + "\"limit\":" + response.limit() + ","
                + "\"results\":"
                + JsonText.array(
                        response.results(),
                        WebApiJson::exactSearchJson
                )
                + "}";
    }

    private static String exactSearchJson(ExactSearchResponse response) {
        return "{"
                + "\"query\":" + JsonText.quote(response.query()) + ","
                + "\"algorithmId\":"
                + JsonText.quote(response.algorithmId()) + ","
                + "\"caseSensitive\":" + response.caseSensitive() + ","
                + "\"limit\":" + response.limit() + ","
                + "\"scannedDocumentCount\":"
                + response.scannedDocumentCount() + ","
                + "\"matchedDocumentCount\":"
                + response.matchedDocumentCount() + ","
                + "\"elapsedMillis\":"
                + decimal(response.elapsedMillis()) + ","
                + "\"hitCount\":" + response.hitCount() + ","
                + "\"hits\":"
                + JsonText.array(
                        response.hits(),
                        WebApiJson::exactHit
                )
                + "}";
    }

    private static String exactHit(ExactSearchHit hit) {
        return "{"
                + "\"document\":" + exactDocument(hit.document()) + ","
                + "\"startOffset\":" + hit.startOffset() + ","
                + "\"endOffset\":" + hit.endOffset() + ","
                + "\"snippet\":" + JsonText.quote(hit.snippet())
                + "}";
    }

    private static String exactDocument(Document document) {
        return "{"
                + "\"id\":" + JsonText.quote(document.id()) + ","
                + "\"text\":" + JsonText.quote(document.text()) + ","
                + "\"title\":" + JsonText.quote(document.title()) + ","
                + "\"uri\":"
                + (document.uri() == null
                        ? "null"
                        : JsonText.quote(document.uri().toString()))
                + "}";
    }

    static String multiPatternSearch(MultiPatternSearchResponse response) {
        return multiPatternSearchJson(response);
    }

    static String multiPatternSearchComparison(
            MultiPatternSearchComparisonResponse response
    ) {
        return "{"
                + "\"patterns\":"
                + JsonText.arrayOfStrings(response.patterns()) + ","
                + "\"caseSensitive\":" + response.caseSensitive() + ","
                + "\"limit\":" + response.limit() + ","
                + "\"results\":"
                + JsonText.array(
                        response.results(),
                        WebApiJson::multiPatternSearchJson
                )
                + "}";
    }

    private static String multiPatternSearchJson(
            MultiPatternSearchResponse response
    ) {
        return "{"
                + "\"patterns\":"
                + JsonText.arrayOfStrings(response.patterns()) + ","
                + "\"algorithmId\":"
                + JsonText.quote(response.algorithmId()) + ","
                + "\"caseSensitive\":" + response.caseSensitive() + ","
                + "\"limit\":" + response.limit() + ","
                + "\"scannedDocumentCount\":"
                + response.scannedDocumentCount() + ","
                + "\"matchedDocumentCount\":"
                + response.matchedDocumentCount() + ","
                + "\"totalMatchCount\":"
                + response.totalMatchCount() + ","
                + "\"elapsedMillis\":"
                + decimal(response.elapsedMillis()) + ","
                + "\"hitCount\":" + response.hitCount() + ","
                + "\"hits\":"
                + JsonText.array(
                        response.hits(),
                        WebApiJson::multiPatternHit
                )
                + "}";
    }

    private static String multiPatternHit(MultiPatternSearchHit hit) {
        return "{"
                + "\"document\":" + exactDocument(hit.document()) + ","
                + "\"pattern\":" + JsonText.quote(hit.pattern()) + ","
                + "\"startOffset\":" + hit.startOffset() + ","
                + "\"endOffset\":" + hit.endOffset() + ","
                + "\"snippet\":" + JsonText.quote(hit.snippet())
                + "}";
    }

    static String contextSearch(ContextSearchResponse response) {
        return contextSearchJson(response);
    }

    static String contextSearchComparison(
            ContextSearchComparisonResponse response
    ) {
        return "{"
                + "\"query\":" + JsonText.quote(response.query()) + ","
                + "\"caseSensitive\":" + response.caseSensitive() + ","
                + "\"contextWords\":" + response.contextWords() + ","
                + "\"limit\":" + response.limit() + ","
                + "\"results\":"
                + JsonText.array(
                        response.results(),
                        WebApiJson::contextSearchJson
                )
                + "}";
    }

    private static String contextSearchJson(ContextSearchResponse response) {
        return "{"
                + "\"query\":" + JsonText.quote(response.query()) + ","
                + "\"algorithmId\":"
                + JsonText.quote(response.algorithmId()) + ","
                + "\"caseSensitive\":" + response.caseSensitive() + ","
                + "\"contextWords\":" + response.contextWords() + ","
                + "\"limit\":" + response.limit() + ","
                + "\"scannedDocumentCount\":"
                + response.scannedDocumentCount() + ","
                + "\"matchedDocumentCount\":"
                + response.matchedDocumentCount() + ","
                + "\"totalMatchCount\":"
                + response.totalMatchCount() + ","
                + "\"elapsedMillis\":"
                + decimal(response.elapsedMillis()) + ","
                + "\"hitCount\":" + response.hitCount() + ","
                + "\"hits\":"
                + JsonText.array(
                        response.hits(),
                        WebApiJson::contextHit
                )
                + "}";
    }

    private static String contextHit(ContextSearchHit hit) {
        return "{"
                + "\"document\":" + compactDocument(hit.document()) + ","
                + "\"query\":" + JsonText.quote(hit.query()) + ","
                + "\"startOffset\":" + hit.startOffset() + ","
                + "\"endOffset\":" + hit.endOffset() + ","
                + "\"leftContext\":"
                + JsonText.quote(hit.leftContext()) + ","
                + "\"match\":" + JsonText.quote(hit.match()) + ","
                + "\"rightContext\":"
                + JsonText.quote(hit.rightContext()) + ","
                + "\"snippet\":" + JsonText.quote(hit.snippet())
                + "}";
    }

    static String similaritySearch(SimilaritySearchResponse response) {
        return similaritySearchJson(response);
    }

    static String similaritySearchComparison(
            SimilaritySearchComparisonResponse response
    ) {
        return "{"
                + "\"minScore\":" + decimal(response.minScore()) + ","
                + "\"limit\":" + response.limit() + ","
                + "\"results\":"
                + JsonText.array(
                        response.results(),
                        WebApiJson::similaritySearchJson
                )
                + "}";
    }

    private static String similaritySearchJson(
            SimilaritySearchResponse response
    ) {
        return "{"
                + "\"algorithmId\":"
                + JsonText.quote(response.algorithmId()) + ","
                + "\"minScore\":" + decimal(response.minScore()) + ","
                + "\"limit\":" + response.limit() + ","
                + "\"scannedDocumentCount\":"
                + response.scannedDocumentCount() + ","
                + "\"comparedPairCount\":"
                + response.comparedPairCount() + ","
                + "\"matchedPairCount\":"
                + response.matchedPairCount() + ","
                + "\"elapsedMillis\":"
                + decimal(response.elapsedMillis()) + ","
                + "\"hitCount\":" + response.hitCount() + ","
                + "\"hits\":"
                + JsonText.array(
                        response.hits(),
                        WebApiJson::similarityHit
                )
                + "}";
    }

    private static String similarityHit(SimilarDocumentHit hit) {
        return "{"
                + "\"firstDocument\":"
                + compactDocument(hit.firstDocument()) + ","
                + "\"secondDocument\":"
                + compactDocument(hit.secondDocument()) + ","
                + "\"score\":" + decimal(hit.score()) + ","
                + "\"metric\":" + JsonText.quote(hit.metric())
                + "}";
    }

    static String corpusStatistics(CorpusStatisticsResponse response) {
        return corpusStatisticsJson(response);
    }

    static String corpusStatisticsComparison(
            CorpusStatisticsComparisonResponse response
    ) {
        return "{"
                + "\"topTermLimit\":" + response.topTermLimit() + ","
                + "\"results\":"
                + JsonText.array(
                        response.results(),
                        WebApiJson::corpusStatisticsJson
                )
                + "}";
    }

    private static String corpusStatisticsJson(
            CorpusStatisticsResponse response
    ) {
        return "{"
                + "\"algorithmId\":"
                + JsonText.quote(response.algorithmId()) + ","
                + "\"documentCount\":" + response.documentCount() + ","
                + "\"totalTokenCount\":" + response.totalTokenCount() + ","
                + "\"uniqueTermEstimate\":"
                + response.uniqueTermEstimate() + ","
                + "\"topTermLimit\":" + response.topTermLimit() + ","
                + "\"topTermCount\":" + response.topTermCount() + ","
                + "\"elapsedMillis\":"
                + decimal(response.elapsedMillis()) + ","
                + "\"memoryBytesApprox\":"
                + response.memoryBytesApprox() + ","
                + "\"summary\":" + JsonText.quote(response.summary()) + ","
                + "\"topTerms\":"
                + JsonText.array(
                        response.topTerms(),
                        WebApiJson::corpusTermStat
                )
                + "}";
    }

    private static String corpusTermStat(CorpusTermStat stat) {
        return "{"
                + "\"term\":" + JsonText.quote(stat.term()) + ","
                + "\"count\":" + stat.count()
                + "}";
    }

    static String vectorSearch(VectorSearchResponse response) {
        return vectorSearchJson(response);
    }

    static String vectorSearchComparison(
            VectorSearchComparisonResponse response
    ) {
        return "{"
                + "\"query\":" + JsonText.quote(response.query()) + ","
                + "\"limit\":" + response.limit() + ","
                + "\"results\":"
                + JsonText.array(
                        response.results(),
                        WebApiJson::vectorSearchJson
                )
                + "}";
    }

    private static String vectorSearchJson(VectorSearchResponse response) {
        return "{"
                + "\"query\":" + JsonText.quote(response.query()) + ","
                + "\"algorithmId\":"
                + JsonText.quote(response.algorithmId()) + ","
                + "\"limit\":" + response.limit() + ","
                + "\"scannedDocumentCount\":"
                + response.scannedDocumentCount() + ","
                + "\"elapsedMillis\":"
                + decimal(response.elapsedMillis()) + ","
                + "\"hitCount\":" + response.hitCount() + ","
                + "\"summary\":" + JsonText.quote(response.summary()) + ","
                + "\"hits\":"
                + JsonText.array(response.hits(), WebApiJson::vectorHit)
                + "}";
    }

    private static String vectorHit(VectorSearchHit hit) {
        return "{"
                + "\"document\":" + compactDocument(hit.document()) + ","
                + "\"score\":" + decimal(hit.score()) + ","
                + "\"explanation\":"
                + JsonText.quote(hit.explanation())
                + "}";
    }

    static String indexed(Document document) {
        return "{\"indexed\":" + document(document) + "}";
    }

    static String batch(BatchIndexingReport report, String filename) {
        return "{"
                + "\"filename\":" + JsonText.quote(filename) + ","
                + "\"documentCount\":" + report.documentCount() + ","
                + "\"requestedParallelism\":"
                + report.requestedParallelism() + ","
                + "\"workerCount\":" + report.workerCount() + ","
                + "\"segmentCount\":" + report.segmentCount() + ","
                + "\"analysisMillis\":" + decimal(report.analysisMillis()) + ","
                + "\"mergeMillis\":" + decimal(report.mergeMillis()) + ","
                + "\"saveMillis\":" + decimal(report.saveMillis()) + ","
                + "\"totalMillis\":" + decimal(report.totalMillis())
                + "}";
    }

    static String storage(SearchStorageReport report) {
        return "{"
                + "\"documentCount\":" + report.documentCount() + ","
                + "\"location\":" + JsonText.quote(report.location())
                + "}";
    }

    static String benchmarkSnapshots(
            List<BenchmarkDemoSnapshot> snapshots
    ) {
        return JsonText.array(snapshots, snapshot -> "{"
                + "\"taskId\":" + JsonText.quote(snapshot.taskId()) + ","
                + "\"title\":" + JsonText.quote(snapshot.title()) + ","
                + "\"description\":"
                + JsonText.quote(snapshot.description()) + ","
                + "\"runId\":" + nullable(snapshot.runId()) + ","
                + "\"state\":"
                + (snapshot.state() == null
                ? "null"
                : JsonText.quote(snapshot.state().name())) + ","
                + "\"createdAt\":" + instant(snapshot.createdAt()) + ","
                + "\"startedAt\":" + instant(snapshot.startedAt()) + ","
                + "\"finishedAt\":" + instant(snapshot.finishedAt()) + ","
                + "\"resultUpdatedAt\":"
                + instant(snapshot.resultUpdatedAt()) + ","
                + "\"results\":"
                + (snapshot.resultJson() == null
                ? "null"
                : snapshot.resultJson())
                + "}");
    }

    static String taskDefinitions(List<DemoTaskDefinition> definitions) {
        return JsonText.array(definitions, definition -> "{"
                + "\"id\":" + JsonText.quote(definition.id()) + ","
                + "\"title\":" + JsonText.quote(definition.title()) + ","
                + "\"description\":"
                + JsonText.quote(definition.description()) + ","
                + "\"benchmark\":" + definition.benchmark()
                + "}");
    }

    static String taskSnapshots(List<DemoTaskSnapshot> snapshots) {
        return JsonText.array(snapshots, WebApiJson::taskSnapshot);
    }

    static String taskSnapshot(DemoTaskSnapshot snapshot) {
        return "{"
                + "\"runId\":" + JsonText.quote(snapshot.runId()) + ","
                + "\"taskId\":" + JsonText.quote(snapshot.taskId()) + ","
                + "\"title\":" + JsonText.quote(snapshot.title()) + ","
                + "\"state\":" + JsonText.quote(snapshot.state().name()) + ","
                + "\"createdAt\":" + instant(snapshot.createdAt()) + ","
                + "\"startedAt\":" + instant(snapshot.startedAt()) + ","
                + "\"finishedAt\":" + instant(snapshot.finishedAt()) + ","
                + "\"exitCode\":"
                + (snapshot.exitCode() == null ? "null" : snapshot.exitCode())
                + ",\"log\":" + JsonText.quote(snapshot.log())
                + "}";
    }

    private static String nullable(String value) {
        return value == null ? "null" : JsonText.quote(value);
    }

    private static String instant(Instant value) {
        return value == null ? "null" : JsonText.quote(value.toString());
    }

    private static String decimal(double value) {
        return String.format(Locale.ROOT, "%.3f", value);
    }
}
