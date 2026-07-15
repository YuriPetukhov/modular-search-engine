# comparison-lucene

Модуль содержит адаптер Apache Lucene к общему контракту
`InvertedIndexAlgorithm` и ручную программу проверки трёх движков.

## Адаптер

`LuceneInvertedIndexAdapter` использует:

```text
ByteBuffersDirectory
IndexWriter
near-real-time DirectoryReader
IndexSearcher
dirty-флаг для обновления поискового представления
```

Документ хранится так:

```text
documentId → StringField, indexed + stored
term       → повторяющийся StringField, indexed
```

AND строится через `MUST`, OR — через `SHOULD` с
`minimumShouldMatch = 1`. Запрос оборачивается в `ConstantScoreQuery`,
поскольку собственные индексы не вычисляют score.

После добавления документов адаптер помечает поисковое представление как
устаревшее. Метод `prepareForSearch()` обновляет `DirectoryReader` один раз
перед серией запросов. Его вызов необязателен: первый `search()` или
`countMatches()` после записи выполнит обновление автоматически, поэтому
старый сценарий `putDocument() -> search()` остаётся рабочим.

## Два режима запроса

Полная материализация:

```java
List<String> search(List<String> terms, SearchMode mode);
```

Она извлекает stored `documentId`, создаёт список и сортирует его.

Query-only режим:

```java
long countMatches(List<String> terms, SearchMode mode);
```

Lucene-адаптер вызывает `IndexSearcher.count(Query)`, не извлекая stored
fields и не создавая список внешних ID.

## Ручная проверка

```powershell
mvn -pl comparison-lucene -am clean test
```

Main-класс:

```text
de.yuripetukhov.search.comparison.lucene.LuceneComparisonMain
```

Он проверяет точное совпадение результатов и count у sorted, hash и
Lucene. Для Lucene подготовка reader выполняется после загрузки всех
документов и включается во время построения индекса. Затем программа
выводит два блока измерений:

```text
query-only count
full materialization
```

## JMH

Полноценный JMH benchmark расположен в отдельном модуле
`search-benchmark`. Инструкции находятся в корневом
[`../README.md`](../README.md), [`../docs/benchmark-results.md`](../docs/benchmark-results.md) и [`../docs/large-dataset-benchmarks.md`](../docs/large-dataset-benchmarks.md).
