package de.yuripetukhov.search.comparison.lucene;

import de.yuripetukhov.search.api.search.SearchMode;
import de.yuripetukhov.search.spi.index.InvertedIndexAlgorithm;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.core.KeywordAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.StringField;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.index.StoredFields;
import org.apache.lucene.index.Term;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.Query;
import org.apache.lucene.search.ScoreDoc;
import org.apache.lucene.search.TopDocs;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.apache.lucene.store.Directory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class LuceneInvertedIndexAdapter
        implements InvertedIndexAlgorithm, AutoCloseable {

    private static final String DOCUMENT_ID_FIELD = "documentId";
    private static final String TERM_FIELD = "term";

    private final Directory directory;
    private final Analyzer analyzer;
    private final IndexWriter writer;
    private final LuceneBooleanQueryFactory queryFactory =
            new LuceneBooleanQueryFactory(TERM_FIELD);
    private final Set<String> documentIds = new HashSet<>();

    private DirectoryReader reader;
    private IndexSearcher searcher;
    private boolean refreshRequired = true;
    private boolean closed;

    public LuceneInvertedIndexAdapter() {
        try {
            directory = new ByteBuffersDirectory();
            analyzer = new KeywordAnalyzer();

            IndexWriterConfig writerConfig =
                    new IndexWriterConfig(analyzer);

            writerConfig.setOpenMode(
                    IndexWriterConfig.OpenMode.CREATE
            );

            writer = new IndexWriter(directory, writerConfig);
        } catch (IOException exception) {
            throw new LuceneAdapterException(
                    "Failed to create Lucene index",
                    exception
            );
        }
    }

    @Override
    public synchronized void putDocument(
            String documentId,
            List<String> terms
    ) {
        ensureOpen();

        String normalizedDocumentId = requireDocumentId(documentId);
        Set<String> uniqueTerms = normalizedTerms(terms);

        Document document = new Document();
        document.add(
                new StringField(
                        DOCUMENT_ID_FIELD,
                        normalizedDocumentId,
                        Field.Store.YES
                )
        );

        for (String term : uniqueTerms) {
            document.add(
                    new StringField(
                            TERM_FIELD,
                            term,
                            Field.Store.NO
                    )
            );
        }

        try {
            if (documentIds.contains(normalizedDocumentId)) {
                writer.updateDocument(
                        new Term(
                                DOCUMENT_ID_FIELD,
                                normalizedDocumentId
                        ),
                        document
                );
            } else {
                writer.addDocument(document);
            }

            documentIds.add(normalizedDocumentId);
            refreshRequired = true;
        } catch (IOException exception) {
            throw new LuceneAdapterException(
                    "Failed to index document "
                            + normalizedDocumentId,
                    exception
            );
        }
    }

    @Override
    public synchronized List<String> search(
            List<String> terms,
            SearchMode mode
    ) {
        ensureOpen();
        Objects.requireNonNull(mode, "Search mode must not be null");

        Set<String> uniqueTerms = normalizedTerms(terms);

        if (uniqueTerms.isEmpty() || documentIds.isEmpty()) {
            return List.of();
        }

        try {
            refreshSearcherIfRequired();
            Query query = queryFactory.create(uniqueTerms, mode);
            TopDocs topDocs = searcher.search(
                    query,
                    documentIds.size()
            );

            List<String> result = new ArrayList<>(
                    topDocs.scoreDocs.length
            );
            StoredFields storedFields = searcher.storedFields();

            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                Document document = storedFields.document(
                        scoreDoc.doc
                );

                result.add(document.get(DOCUMENT_ID_FIELD));
            }

            result.sort(String::compareTo);
            return List.copyOf(result);
        } catch (IOException exception) {
            throw new LuceneAdapterException(
                    "Failed to execute Lucene "
                            + mode
                            + " search",
                    exception
            );
        }
    }

    @Override
    public synchronized long countMatches(
            List<String> terms,
            SearchMode mode
    ) {
        ensureOpen();
        Objects.requireNonNull(mode, "Search mode must not be null");

        Set<String> uniqueTerms = normalizedTerms(terms);

        if (uniqueTerms.isEmpty() || documentIds.isEmpty()) {
            return 0L;
        }

        try {
            refreshSearcherIfRequired();
            return searcher.count(queryFactory.create(uniqueTerms, mode));
        } catch (IOException exception) {
            throw new LuceneAdapterException(
                    "Failed to count Lucene "
                            + mode
                            + " matches",
                    exception
            );
        }
    }

    @Override
    public synchronized int documentCount() {
        ensureOpen();
        return documentIds.size();
    }





    public synchronized void prepareForSearch() {
        ensureOpen();

        try {
            refreshSearcherIfRequired();
        } catch (IOException exception) {
            throw new LuceneAdapterException(
                    "Failed to prepare Lucene index for search",
                    exception
            );
        }
    }

    private void refreshSearcherIfRequired() throws IOException {
        if (!refreshRequired && searcher != null) {
            return;
        }

        if (reader == null) {
            reader = DirectoryReader.open(writer);
            searcher = new IndexSearcher(reader);
            refreshRequired = false;
            return;
        }

        DirectoryReader changedReader =
                DirectoryReader.openIfChanged(reader, writer);

        if (changedReader != null) {
            DirectoryReader previousReader = reader;
            reader = changedReader;
            searcher = new IndexSearcher(changedReader);
            previousReader.close();
        }

        refreshRequired = false;
    }

    private Set<String> normalizedTerms(List<String> terms) {
        Objects.requireNonNull(terms, "Terms must not be null");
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

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException(
                    "Lucene adapter is already closed"
            );
        }
    }

    @Override
    public synchronized void close() {
        if (closed) {
            return;
        }

        closed = true;
        IOException failure = null;

        if (reader != null) {
            try {
                reader.close();
            } catch (IOException exception) {
                failure = exception;
            }
        }

        try {
            writer.close();
        } catch (IOException exception) {
            failure = appendFailure(failure, exception);
        }

        analyzer.close();

        try {
            directory.close();
        } catch (IOException exception) {
            failure = appendFailure(failure, exception);
        }

        if (failure != null) {
            throw new LuceneAdapterException(
                    "Failed to close Lucene adapter",
                    failure
            );
        }
    }

    private IOException appendFailure(
            IOException current,
            IOException next
    ) {
        if (current == null) {
            return next;
        }

        current.addSuppressed(next);
        return current;
    }
}
