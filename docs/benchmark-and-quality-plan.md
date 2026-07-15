# Методика benchmark и оценки качества

Документ задаёт воспроизводимую методику сравнения поисковых режимов. Он дополняет JMH-бенчмарки проекта требованиями к измерению производительности, корректности и качества результатов.

## Общие правила измерения

Для честного сравнения нужно фиксировать:

```text
JDK version
OS и CPU
размер heap, если он задан явно
размер корпуса
источник данных
число документов
среднюю длину документа
количество запросов
warmup / measurement настройки, если используется JMH
```

Быстрые Web UI/API-измерения подходят для smoke-проверок и интерактивной диагностики. Итоговые технические выводы должны основываться на отдельных воспроизводимых benchmark-сценариях.

## Метрики по режимам

| Режим | Метрики производительности | Метрики качества / корректности |
|---|---|---|
| Boolean/BM25 | query time, candidate count, top-k time | ожидаемые документы, Precision@K, Recall@K, NDCG |
| Exact phrase | elapsedMillis, scannedDocumentCount, hitCount | naive и Boyer-Moore возвращают одинаковые offsets |
| Multi-pattern | elapsedMillis, scannedDocumentCount, hitCount | naive и Aho-Corasick возвращают одинаковые pattern matches |
| Context/KWIC | elapsedMillis, hitCount, contextWords | совпадение находится в правильном левом/правом контексте |
| Similarity | comparedPairCount, matchedPairCount, elapsedMillis | ручная проверка похожих пар, overlap SimHash/Jaccard |
| Corpus statistics | totalTokenCount, uniqueTermEstimate, memoryBytesApprox | error rate approximate vs exact, top terms overlap |
| Vector search | elapsedMillis, hitCount, score distribution | ручная релевантность top-k, сравнение с BM25 |

## Что является baseline

| Режим | Baseline | Оптимизированный / альтернативный вариант |
|---|---|---|
| Exact phrase | naive scan | Boyer-Moore |
| Multi-pattern | naive per-pattern scan | Aho-Corasick |
| Top-K | full sort | bounded priority queue |
| Corpus statistics | exact HashMap | HyperLogLog + Count-Min Sketch |
| Similarity | Jaccard token sets | SimHash fingerprint |
| Vector search | hashing vector | TF-IDF vector |

Для некоторых режимов `baseline` не означает «хуже». Например, exact HashMap для маленького корпуса может быть быстрее approximate sketches, потому что не имеет дополнительного overhead. Sketch-структуры интересны именно для больших потоков и ограниченной памяти.

## Рекомендуемая матрица измерений

```text
1. Small corpus: MkDocs Sitemap, около 20 документов.
   Цель: проверить корректность и демонстрацию UI/API.

2. Medium synthetic corpus: 10 000 документов.
   Цель: увидеть разницу naive/Boyer-Moore, naive/Aho-Corasick, exact/sketch.

3. Large synthetic corpus: 50 000–100 000 документов.
   Цель: проверить scaling, memory, snapshot и runtime-подготовку.

4. Real text corpus: Wiki/PDF-журналы после появления local directory/Tika source.
   Цель: оценить качество поиска, контексты и похожесть документов.
```

## Качество поиска

Для классического BM25 и vector search можно использовать небольшой набор ручных запросов:

```text
configuration file
how to configure plugins
theme navigation
Markdown extensions
```

Для каждого запроса вручную отметить релевантные документы и посчитать:

```text
Precision@5
Precision@10
Recall@10
NDCG@10
```

Это особенно важно для будущего hybrid/semantic search. Скорость сама по себе не доказывает качество выдачи.

## Approximate algorithms

Для HyperLogLog и Count-Min Sketch полезно сравнивать approximate-результат с exact baseline:

```text
uniqueTermEstimateError = abs(sketchUnique - exactUnique) / exactUnique
frequencyOverestimation = sketchCount(term) - exactCount(term)
topTermsOverlap@K = |exactTopK ∩ sketchTopK| / K
```

Count-Min Sketch обычно не занижает частоту, но может завышать её из-за hash-collisions. Поэтому top terms следует сравнивать с exact baseline.

## Similarity search

Для SimHash/Jaccard нужно разделять:

```text
near duplicates
same topic documents
shared template/navigation noise
```

HTML-документы из одного сайта могут казаться похожими из-за общих элементов темы или повторяющегося служебного текста. Поэтому для production-качества нужны better content extraction, stopwords и возможно сравнение по chunks.

## Vector search

Vector search — подготовительный локальный baseline, а не настоящий embedding search. Поэтому корректная формулировка benchmark:

> Сравниваются локальные лексические векторные представления документов. Этот режим показывает архитектурную готовность к semantic retrieval, но не заявляет качество LLM embeddings.

Для полноценного semantic benchmark в будущем нужны:

```text
DocumentChunk
EmbeddingModel
VectorIndex
набор размеченных запросов
метрики Precision@K / Recall@K / NDCG
```
