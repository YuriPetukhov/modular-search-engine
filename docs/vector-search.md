# Vector search baseline

Vector search добавляет отдельный режим поиска по близости векторных представлений. Он не заменяет Boolean Search, BM25, exact phrase search, Aho-Corasick, KWIC, Similarity search и Corpus statistics. Новый режим показывает ещё один класс retrieval-задачи: представить запрос и документы векторно и ранжировать документы по близости векторов.

Важно: текущая реализация — **не полноценный AI/semantic search с LLM embeddings**. Чтобы проект оставался самодостаточным Java/Maven-приложением без внешних API, реализованы локальные лексические векторы. Архитектура предусматривает дальнейшее расширение этой ветки настоящими `EmbeddingModel` и vector index.

## Что добавлено

Новый plugin-модуль:

```text
plugins/vector-search-plugin
```

Новые алгоритмы:

```text
hashing-vector-search
```

Локальный hashing-vector baseline: токены отображаются в фиксированное число измерений через hashing trick, затем считается cosine similarity.

```text
tfidf-vector-search
```

Лексический baseline: для документов и запроса строятся TF-IDF-векторы, затем считается cosine similarity.

Новый сервис:

```text
VectorSearchService
```

Новые HTTP endpoints:

```text
POST /api/search/vector
POST /api/search/vector/compare
```

Новые Console UI команды:

```text
vector hashing-vector-search 20 how to configure plugins
vector tfidf-vector-search 20 how to configure plugins
vector-compare 20 how to configure plugins
```

## Чем это отличается от BM25

BM25 использует инвертированный индекс и статистику термов. Он хорошо подходит для классического полнотекстового поиска, точных терминов, названий классов, конфигов и редких слов.

Vector search ранжирует документы по близости векторных представлений. В текущей реализации векторы остаются лексическими, поэтому это подготовительный baseline. В дальнейшем планируется расширение этой ветки настоящими embeddings:

```text
query -> embedding vector
chunk/document -> embedding vector
nearest vectors -> ranked hits
```

## Почему это полезно для архитектуры

Vector search проверяет, что plugin-система поддерживает не только новые индексы и алгоритмы поиска строк, но и другой retrieval-подход:

```text
DocumentSource / SourceSyncService / SearchService.documents()
→ VectorSearchService
→ DocumentVectorSearchAlgorithm
→ VectorSearchResponse
→ Web UI / Console UI / HTTP API
```

То есть общая инфраструктура загрузки, хранения, Web UI и Console UI остаётся общей, а меняется только поисковая стратегия.

## Как проверить через PowerShell

```powershell
$body = @{
  query = "how to configure plugins"
  algorithmId = "hashing-vector-search"
  limit = "20"
}

Invoke-RestMethod `
  -Method Post `
  -Uri "http://127.0.0.1:8080/api/search/vector" `
  -ContentType "application/x-www-form-urlencoded" `
  -Body $body
```

Сравнение алгоритмов:

```powershell
$body = @{
  query = "how to configure plugins"
  limit = "20"
}

Invoke-RestMethod `
  -Method Post `
  -Uri "http://127.0.0.1:8080/api/search/vector/compare" `
  -ContentType "application/x-www-form-urlencoded" `
  -Body $body
```

## Ограничения

- это не настоящий semantic search по смыслу;
- нет внешней embedding-модели;
- нет chunking и отдельного vector index;
- поиск пока пересчитывает локальные представления поверх текущих документов;
- нет ANN/HNSW.

## Следующие шаги

Логичное дальнейшее развитие:

```text
1. DocumentChunk вместо поиска только по целым документам.
2. EmbeddingModel SPI.
3. Реальный embedding-плагин или импорт заранее рассчитанных векторов.
4. VectorIndex SPI: in-memory cosine baseline, затем HNSW.
5. Hybrid search: BM25 + vector score.
6. RAG-answer layer с цитированием найденных фрагментов.
```
