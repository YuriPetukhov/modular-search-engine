# Сводка поисковых режимов и алгоритмов

Этот документ фиксирует результат расширения проекта и показывает, как одна plugin-архитектура поддерживает разные классы retrieval-задач.

Главная идея: проект больше не демонстрирует только один классический полнотекстовый поиск. Он стал учебной платформой, где можно сравнивать:

```text
1. оптимизации внутри классического поиска;
2. отдельные алгоритмические режимы поиска строк и шаблонов;
3. аналитические режимы для корпуса;
4. альтернативный vector retrieval как подготовку к semantic search.
```

## Карта режимов

| Режим | Что ищет | Алгоритмы | Тип развития | Связь с курсом |
|---|---|---|---|---|
| Boolean Search | документы, содержащие термы запроса | sorted postings, hash postings | классический search baseline | множества, hash tables, сортировка, merge |
| Ranked Search | релевантные документы по запросу | BM25 + top-k | классический retrieval + ranking | heap, сортировка, статистика |
| Exact phrase search | точное вхождение одной фразы | naive, Boyer-Moore | отдельная функция + оптимизированный вариант | алгоритм Бойера-Мура |
| Multi-pattern search | множество слов/фраз за один проход | naive, Aho-Corasick | отдельная функция + оптимизированный вариант | алгоритм Ахо-Корасика, автомат |
| Context / KWIC | употребления слова или фразы с контекстом | naive/Boyer-Moore + context extractor | корпусный анализ поверх точного поиска | поиск подстроки, обработка текста |
| Similarity search | похожие пары документов | SimHash, Jaccard baseline | альтернативная задача: похожесть документов | SimHash, множества, Hamming distance |
| Corpus statistics | статистика токенов корпуса | exact HashMap, HyperLogLog, Count-Min Sketch | аналитика корпуса + approximate algorithms | HyperLogLog, Count-Min Sketch, hash functions |
| Vector search | документы, близкие к запросу в векторном представлении | hashing vector, TF-IDF vector | vector retrieval baseline | векторы, cosine similarity, hashing trick |

## Оптимизация или другой подход

Важно разделять два типа развития.

### Оптимизированная версия той же задачи

Задача остаётся прежней, но алгоритм становится быстрее, компактнее или масштабируемее.

Примеры в проекте:

```text
exact phrase search:
  naive scan
  vs Boyer-Moore

multi-pattern search:
  naive проверка каждого шаблона
  vs Aho-Corasick

top-k:
  full sort
  vs bounded priority queue

corpus statistics:
  exact HashMap
  vs approximate sketch-структуры
```

Здесь можно честно сравнивать время, память и совпадение результата, потому что задача почти одна и та же.

### Альтернативный retrieval-подход

Задача меняется. Новый режим отвечает на другой вопрос.

```text
BM25:
  Какие документы релевантны термам запроса?

Exact phrase:
  Где точно встречается эта строка?

Aho-Corasick:
  Где встречается любой шаблон из словаря?

KWIC:
  В каком контексте употребляется слово или фраза?

SimHash/Jaccard:
  Какие документы похожи между собой?

Corpus statistics:
  Какие термы часто встречаются в корпусе и сколько уникальных терминов есть?

Vector search:
  Какие документы близки к запросу в векторном пространстве?
```

Такой режим не является оптимизацией BM25. Он расширяет поисковую платформу.

## Как это подтверждает plugin-архитектуру

Все режимы используют общую инфраструктуру:

```text
DocumentSource
→ SourceSyncService
→ DocumentRepository
→ Web UI / Console UI / HTTP API
→ plugin-specific service
→ plugin-specific algorithms
```

При этом меняются только SPI и плагины конкретного режима:

```text
ExactTextSearchAlgorithm
MultiPatternSearchAlgorithm
ContextSearchService
DocumentSimilarityAlgorithm
CorpusStatisticsAlgorithm
DocumentVectorSearchAlgorithm
```

Это демонстрирует, что plugin-система умеет подключать не только разные реализации одного индекса, но и разные классы алгоритмических задач.

## Итоговая характеристика

Текущая версия сочетает классический полнотекстовый поиск на основе инвертированного индекса и BM25 с независимыми режимами обработки текста: exact phrase search через Boyer-Moore, multi-pattern search через Aho-Corasick, KWIC-контексты, поиск похожих документов через SimHash и Jaccard, статистику корпуса через HyperLogLog и Count-Min Sketch, а также базовые реализации vector search. Благодаря общим SPI-контрактам система представляет собой модульную платформу для подключения, проверки и сравнения различных retrieval-подходов.

## Ограничения новых поисковых режимов

- Vector search не использует внешние LLM embeddings.
- KWIC пока извлекает контекст из полного текста документа и не хранит отдельный positional index.
- Similarity search сравнивает пары документов в памяти и не оптимизирован для миллионов документов.
- Corpus statistics пересчитывается по текущему repository, а не поддерживает инкрементальные streaming counters.
- Web UI остаётся демонстрационным интерфейсом, а не production search portal.

## Следующие архитектурные шаги

```text
1. Positional index для phrase/proximity/KWIC без полного сканирования текста.
2. Integer document IDs и compressed postings.
3. Local directory + Apache Tika source для PDF/DOCX/PPTX.
4. Chunking: DocumentChunk вместо поиска только по полным документам.
5. EmbeddingModel SPI и настоящий vector index.
6. Hybrid search: BM25 + vector score.
7. RAG layer: ответы на основе найденных фрагментов с цитированием источников.
```
