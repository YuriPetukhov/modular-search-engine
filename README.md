# Modular Search Engine

Модульный полнотекстовый поисковый движок на Java 17, разработанный как дипломный проект курса **«Алгоритмы и структуры данных»**.

Проект реализует собственный поисковый pipeline: загрузку и анализ документов, построение инвертированного индекса, Boolean Search, ранжирование BM25, выбор top-k, параллельную индексацию и сохранение состояния. Альтернативные структуры данных и алгоритмы сравниваются между собой и с Apache Lucene с помощью JMH.

> **Статус:** законченная учебная и демонстрационная версия. Проект пригоден для экспериментов, изучения алгоритмов и прототипирования, но пока не является production-ready корпоративным поисковиком.

## Быстрый старт

Сначала необходимо собрать проект и подготовить каталог `runtime/plugins`. Обычный `mvn exec:java` не копирует plugin JAR автоматически.

```powershell
.\scripts\prepare-runtime.ps1
mvn -pl search-application exec:java "-Dexec.args=config/application.properties"
```

После запуска Web UI доступен по адресу:

```text
http://127.0.0.1:8080
```

`prepare-runtime.ps1` выполняет `mvn clean verify`, очищает старые plugin JAR и копирует актуальные версии в `runtime/plugins`.

## Возможности

- собственный инвертированный индекс с двумя вариантами postings:
  - отсортированные множества документов;
  - hash-множества документов;
- Boolean Search в режимах `AND` и `OR`;
- ранжирование по BM25;
- отдельный exact phrase search с двумя реализациями: naive baseline и Boyer-Moore;
- поиск множества шаблонов с двумя реализациями: naive baseline и Aho-Corasick;
- KWIC/context search для анализа употребления слов и фраз;
- поиск похожих документов через SimHash и Jaccard baseline;
- статистика корпуса через exact HashMap baseline, HyperLogLog и Count-Min Sketch;
- векторный поиск как подготовительный слой для semantic search: hashing vector и TF-IDF cosine;
- два алгоритма выбора top-k:
  - полная сортировка;
  - ограниченная приоритетная очередь;
- пакетная и параллельная индексация;
- подключаемая архитектура на основе plugin JAR;
- источники документов:
  - TSV;
  - Sitemap XML и HTML-страницы;
- бинарное сохранение индекса, документов и метаданных;
- Console UI и Web mode: Web UI + локальный HTTP API;
- отображение title, URI и snippet в Web-поиске;
- JMH-сравнение собственных реализаций, Apache Lucene, top-k и вариантов параллельной индексации;
- unit- и integration-тесты.

## Архитектура

```mermaid
flowchart LR
    TSV[TSV source] --> Sync[SourceSyncService]
    Sitemap[Sitemap / HTML source] --> Sync
    Manual[Manual input / TSV upload] --> SearchService[SearchService]

    Sync --> Normalize[SourceDocumentNormalizer]
    Normalize --> SearchService

    SearchService --> Analysis[TextAnalysisService]
    Analysis --> Tokenizer[TokenizerAlgorithm]
    SearchService --> Batch[BatchIndexingAlgorithm]
    Batch --> Inverted[InvertedIndexAlgorithm]
    Batch --> Statistics[TermStatisticsIndexAlgorithm]

    SearchService --> Boolean[Boolean Search]
    SearchService --> Ranking[BM25]
    Ranking --> TopK[TopKAlgorithm]

    SearchService --> Exact[ExactSearchService]
    Exact --> Naive[Naive exact search]
    Exact --> BM[Boyer-Moore]

    SearchService --> Patterns[MultiPatternSearchService]
    Patterns --> NaivePatterns[Naive multi-pattern search]
    Patterns --> Aho[Aho-Corasick]

    SearchService --> Context[ContextSearchService / KWIC]
    Context --> Exact

    SearchService --> Similarity[SimilaritySearchService]
    Similarity --> SimHash[SimHash]
    Similarity --> Jaccard[Jaccard baseline]

    SearchService --> CorpusStats[CorpusStatisticsService]
    CorpusStats --> ExactStats[Exact HashMap statistics]
    CorpusStats --> SketchStats[HyperLogLog / Count-Min Sketch]

    SearchService --> Vector[VectorSearchService]
    Vector --> HashingVector[Hashing vector cosine]
    Vector --> TfidfVector[TF-IDF vector cosine]

    SearchService --> Storage[SearchStateStore]
    Storage --> Snapshot[(Binary snapshot)]

    Console[Console UI] --> SearchService
    WebUI[Web UI] --> SearchService
    HTTP[HTTP API] --> SearchService

    Plugins[Plugin JARs] --> Manager[Plugin manager]
    Manager --> Container[Dependency container]
    Container --> SearchService
```

Алгоритмический слой не зависит от конкретного интерфейса, источника документов и Apache Lucene. Реализации выбираются по идентификаторам из `.properties`-конфигурации и загружаются из `runtime/plugins`.

## Алгоритмы и структуры данных

| Задача | Реализация | Основная идея |
|---|---|---|
| Токенизация | `basic-tokenizer` | нижний регистр и разбиение текста по символам, не являющимся буквами или цифрами |
| Инвертированный индекс | `sorted-inverted-index` | `Map<term, TreeSet<documentId>>`, операции над отсортированными postings |
| Инвертированный индекс | `hash-inverted-index` | `Map<term, HashSet<documentId>>`, операции пересечения и объединения множеств |
| Boolean AND | Sorted postings | пересечение postings, начиная с самого короткого списка |
| Boolean OR | Sorted postings | объединение отсортированных postings |
| Ранжирование | `bm25` | TF, DF, длина документа и средняя длина коллекции |
| Top-k | `full-sort` | сортировка всех кандидатов, `O(n log n)` |
| Top-k | `bounded-priority-queue` | heap размера `k`, `O(n log k)` |
| Exact phrase search | `naive-exact-search` | прямое посимвольное сравнение фразы с каждым возможным стартом в тексте |
| Exact phrase search | `boyer-moore-exact-search` | алгоритм Бойера-Мура с таблицей последнего вхождения символа |
| Multi-pattern search | `naive-multi-pattern-search` | проверка каждого шаблона отдельно |
| Multi-pattern search | `aho-corasick-multi-pattern-search` | автомат Ахо-Корасика для поиска множества шаблонов за один проход |
| Similarity search | `simhash-document-similarity` | 64-битная fingerprint-подпись документа и сравнение по расстоянию Хэмминга |
| Similarity search | `jaccard-token-similarity` | точное сравнение множеств токенов как baseline для похожести документов |
| Corpus statistics | `exact-corpus-statistics` | точный частотный словарь и число уникальных термов через `HashMap` |
| Corpus statistics | `sketch-corpus-statistics` | HyperLogLog для уникальных термов и Count-Min Sketch для приблизительных частот |
| Vector search | `hashing-vector-search` | локальное лексическое embedding-представление через hashing trick и cosine similarity |
| Vector search | `tfidf-vector-search` | TF-IDF векторизация документов и запроса + cosine similarity |
| Параллельная индексация | `parallel-segments` | анализ частей batch в worker-потоках и последующее объединение сегментов |
| Синхронизация доступа | read/write locks | параллельное чтение и эксклюзивное изменение состояния индекса |
| Хранение | `binary-snapshot` | бинарное сохранение документов, метаданных и проанализированных термов |

### Sorted postings и HashSet postings

`SortedInvertedIndexAlgorithm` хранит идентификаторы документов в отсортированном виде. AND и OR выполняются алгоритмами слияния, а результат уже имеет стабильный порядок.

`HashInvertedIndexAlgorithm` использует быстрые операции принадлежности и изменения множества. Перед возвратом результат сортируется для стабильного внешнего поведения.

Проект не предполагает, что одна структура всегда эффективнее другой. Результат зависит от длины postings, количества термов, типа операции и необходимости материализовать полный список документов. Для измерения используется JMH.

## Модули

| Модуль | Назначение |
|---|---|
| `search-api` | модели документов, результатов поиска, отчётов и snapshot |
| `search-spi` | контракты индекса, tokenizer, ranking, top-k, exact search, multi-pattern search, similarity search, corpus statistics, vector search, storage, sources и UI |
| `search-container` | dependency container и разрешение компонентов по ключам |
| `plugin-management` | поиск plugin JAR, чтение descriptors и регистрация плагинов |
| `search-runtime` | runtime-настройки, component bindings и запуск entrypoint |
| `search-core` | координация индексации, поиска, источников, хранения и concurrency |
| `search-application` | bootstrap приложения из конфигурации |
| `plugins/*` | реализации алгоритмов, источников, storage и UI |
| `comparison-lucene` | адаптер Apache Lucene к общему Boolean Search контракту |
| `search-benchmark` | JMH и ручные benchmark-сценарии |
| `coverage-report` | агрегированный JaCoCo-отчёт по модулям проекта |
| `scripts` | подготовка runtime и тестовых наборов |

## Требования

- JDK 17;
- Apache Maven;
- PowerShell для вспомогательных Windows-скриптов;
- доступ в интернет при первой загрузке Maven-зависимостей;
- доступ в интернет при использовании внешнего Sitemap.

Проверка окружения:

```powershell
java -version
mvn -version
```

## Сборка

Полная проверка проекта без подготовки runtime:

```powershell
mvn clean verify
```

Для запуска приложения необходимо отдельно подготовить `runtime/plugins`:

```powershell
.\scripts\prepare-runtime.ps1
```

Скрипт выполняет `mvn clean verify`, очищает старые plugin JAR, копирует актуальные версии и проверяет комплектность runtime. Быстрая подготовка без запуска тестов:

```powershell
.\scripts\prepare-runtime.ps1 -SkipTests
```

`generate-benchmark-dataset.ps1` создаёт синтетический TSV-набор для benchmark-проверок. Скрипт не валидирует файл и не запускает индексацию; проверки индексации, snapshot и correctness описаны отдельно в [`docs/large-dataset-benchmarks.md`](docs/large-dataset-benchmarks.md).

## Запуск

Перед первым запуском и после изменения plugin-модулей выполните:

```powershell
.\scripts\prepare-runtime.ps1
```

Без подготовленного каталога `runtime/plugins` приложение не сможет разрешить configured components.

Главный класс:

```text
de.yuripetukhov.search.application.Main
```

Путь к конфигурации передаётся первым аргументом программы.

### Maven

В PowerShell параметр `-Dexec.args=...` нужно передавать **в кавычках целиком** (`"-Dexec.args=..."`). Иначе PowerShell воспринимает `-Dexec` как свой флаг, и Maven получает ошибку `Unknown lifecycle phase ".args=..."`.

Web UI:

```powershell
mvn -pl search-application exec:java "-Dexec.args=config/application.properties"
```

Console UI:

```powershell
mvn -pl search-application exec:java "-Dexec.args=config/application-console.properties"
```

### Console demo

Автоматический сценарий для Console UI:

```powershell
.\scripts\prepare-runtime.ps1
.\scripts\console-demo.ps1
```

Скрипт сам запускает `search-application` с профилем `config/application-console.properties` и последовательно выполняет демонстрационные команды: просмотр документов, Boolean search, ranked search, exact search, multi-pattern search, context search, similarity search, corpus statistics, vector search и сохранение snapshot. Отдельно поднимать приложение не нужно.

Для запуска с другим профилем:

```powershell
.\scripts\console-demo.ps1 -Config "config/application-console.properties"
```

Для запуска без паузы между командами:

```powershell
.\scripts\console-demo.ps1 -DelaySeconds 0
```

Sitemap MkDocs:

```powershell
mvn -pl search-application exec:java "-Dexec.args=config/application-sitemap-mkdocs.properties"
```

### IntelliJ IDEA

Для Run Configuration типа `Application`:

```text
Main class:        de.yuripetukhov.search.application.Main
Classpath module:  search-application
Program arguments: config/application.properties
Working directory: $PROJECT_DIR$
JRE:               Java 17
```

Для другого профиля достаточно заменить путь в `Program arguments`.

## Конфигурация компонентов

Пример основных bindings:

```properties
plugins.directory=runtime/plugins

application.entrypoint.id=web
search.service.id=basic-search
analysis.service.id=basic-text-analysis
tokenizer.algorithm.id=basic-tokenizer
batch.indexing.algorithm.id=parallel-segments
index.algorithm.id=sorted-inverted-index
ranking.index.id=term-statistics-index
ranking.algorithm.id=bm25
topk.algorithm.id=bounded-priority-queue
storage.store.id=binary-snapshot
```

В рамках экспериментов отдельные реализации выбираются через конфигурацию:

```properties
index.algorithm.id=hash-inverted-index
topk.algorithm.id=full-sort
```

После изменения plugin-модулей необходимо заново подготовить `runtime/plugins` и перезапустить приложение.

## Источники документов

### TSV

Один документ занимает одну строку:

```text
document-id<TAB>document text
```

Пример:

```text
doc-1	Inverted index stores document identifiers by term
doc-2	BM25 ranks documents using term frequency and document length
```

Конфигурация:

```properties
document.sources=sample-tsv
document.source.sample-tsv.type=tsv
document.source.sample-tsv.path=data/sample-documents.tsv
document.source.sample-tsv.delimiter=tab
document.source.sample-tsv.comment-prefix=#
```

TSV-источник передаёт только `id` и `text`. Поля `title` и URI заполняются источниками, которые извлекают такие метаданные, например Sitemap source.

### Sitemap

Sitemap source читает XML Sitemap, загружает разрешённые HTML-страницы, извлекает основной текст и передаёт документы в общий pipeline индексации.

Пример для публичной документации MkDocs:

```properties
document.sources=mkdocs-site

document.source.mkdocs-site.type=sitemap
document.source.mkdocs-site.url=https://www.mkdocs.org/sitemap.xml
document.source.mkdocs-site.allowed-hosts=www.mkdocs.org
document.source.mkdocs-site.max-pages=50
document.source.mkdocs-site.max-sitemaps=10
document.source.mkdocs-site.request-timeout-seconds=20
document.source.mkdocs-site.max-page-bytes=5242880
document.source.mkdocs-site.max-sitemap-bytes=10485760
document.source.mkdocs-site.user-agent=ModularSearchEngineDiploma/0.1
document.source.mkdocs-site.remove-selectors=script,style,noscript,template,svg,nav,footer,.navbar,.modal
document.source.mkdocs-site.content-selector=[role=main]
```

`allowed-hosts` содержит hostname без протокола и пути. `content-selector` зависит от HTML-разметки конкретного сайта: тема MkDocs Classic использует `[role=main]`, тогда как на другом сайте может потребоваться `main`, `article` или иной CSS selector. Неверный selector приводит к пустому либо неполному тексту документа. Для внешних сайтов следует ограничивать объём загрузки и соблюдать правила владельца ресурса.

### Семантика синхронизации

Синхронизация выполняет upsert по идентификатору `sourceId:externalId`:

- новый документ добавляется;
- существующий документ с тем же ID переиндексируется;
- документ, исчезнувший из источника, автоматически не удаляется.

Между batch-ами поиск может видеть уже опубликованную часть источника. Для больших источников `storage.auto-save=false` позволяет избежать полного сохранения snapshot после каждого batch.

## Поиск

### Boolean Search

Поддерживаются режимы:

- `AND` — документ должен содержать все термы;
- `OR` — документ должен содержать хотя бы один терм.

### Ranked Search

BM25 использует частоту терма, документную частоту и нормализацию длины документа. После расчёта score выбираются top-k результатов выбранным алгоритмом.

Web UI показывает:

- title;
- URI;
- snippet;
- внутренний ID документа;
- BM25 score для ranked search.

### Кеширование частых запросов

В текущей реализации top-k вычисляется на каждый запрос, так как релевантность зависит от текста запроса и статистики текущего корпуса. Для часто повторяющихся запросов архитектура допускает добавление кеширующего decorator-плагина над `SearchService`. При изменении индекса кеш сбрасывается или помечается версией индекса.

Дополнительно можно реализовать background warm-up: после новой индексации система берёт наиболее частые запросы, повторно выполняет их на обновлённом корпусе и заполняет кеш свежими результатами. Это снижает задержку для популярных запросов, но требует контроля версий индекса и потокобезопасной инвалидации.

## Binary snapshot

Snapshot сохраняет:

- ID и текст документа;
- title и URI;
- проанализированные термы, необходимые для восстановления индекса и ranking statistics.

Текущий формат — version 2. Snapshot version 1 читается с пустыми `title` и URI и при следующем сохранении записывается в новом формате.

```properties
storage.path=data/search-index.bin
storage.load-on-start=true
storage.auto-save=true
```

## Web mode: Web UI и HTTP API

При `application.entrypoint.id=web` запускается один встроенный HTTP-сервер. Он одновременно отдаёт Web UI и обслуживает локальные `/api/...` endpoints, которыми пользуется интерфейс. Это не отдельный третий режим приложения.

Основные разделы Web UI:

- **Обзор** — активные компоненты, статистика индекса и сохранение snapshot;
- **Поиск** — Boolean Search, BM25 top-k, exact phrase search, multi-pattern search, KWIC/context search, similarity search, corpus statistics и vector search;
- **Индексация** — одиночный документ и TSV upload/import;
- **Источники** — configured sources, запуск sync и отчёты;
- **Документы** — содержимое repository;
- **Плагины** — загруженные плагины и предоставляемые компоненты;
- **Сравнение** — результаты быстрых JMH-сценариев;
- **Тесты и задачи** — разрешённые локальные Maven/JMH-задачи.

Development tasks включаются свойством:

```properties
web.development-tasks.enabled=true
```

Они предназначены для локального loopback-запуска. Произвольное выполнение shell-команд через интерфейс не поддерживается.

## HTTP API

Web UI использует локальный HTTP API. Основные endpoints:

```text
GET  /api/status
GET  /api/plugins
GET  /api/sources
POST /api/sources/{sourceId}/sync
GET  /api/documents
POST /api/documents
POST /api/documents/import
POST /api/search/boolean
POST /api/search/ranked
POST /api/search/exact
POST /api/search/exact/compare
POST /api/search/patterns
POST /api/search/patterns/compare
POST /api/search/context
POST /api/search/context/compare
POST /api/search/similar
POST /api/search/similar/compare
POST /api/statistics/corpus
POST /api/statistics/corpus/compare
POST /api/search/vector
POST /api/search/vector/compare
GET  /api/benchmarks
GET  /api/tasks/definitions
GET  /api/tasks
GET  /api/tasks/{runId}
POST /api/tasks/run/{taskId}
POST /api/tasks/{runId}/cancel
POST /api/storage/save
POST /api/system/shutdown
```

Boolean Search принимает form-поля `query` и `mode` (`and` или `or`), ranked search — `query` и `limit`. Exact search принимает `query`, `algorithmId`, `limit` и `caseSensitive`; endpoint `/api/search/exact/compare` запускает обе реализации exact search на одном запросе. Multi-pattern search принимает `patterns`, `algorithmId`, `limit` и `caseSensitive`; поле `patterns` может содержать шаблоны по одному на строку или через запятую, а `/api/search/patterns/compare` сравнивает naive baseline с Aho-Corasick. Context search принимает `query`, `algorithmId`, `limit`, `contextWords` и `caseSensitive`. Similarity search принимает `algorithmId`, `minScore` и `limit`; `/api/search/similar/compare` сравнивает SimHash и Jaccard baseline на одной коллекции. Corpus statistics принимает `algorithmId` и `topTerms`; `/api/statistics/corpus/compare` сравнивает точный HashMap baseline с approximate-вариантом HyperLogLog + Count-Min Sketch. Vector search принимает `query`, `algorithmId` и `limit`; `/api/search/vector/compare` сравнивает hashing-vector и TF-IDF-vector реализации. `POST /api/documents/import` принимает `multipart/form-data`: поле `file` с TSV-файлом и необязательное поле `parallelism`; размер загрузки ограничивается `web.upload.max-bytes`. TSV import использует тот же формат `id<TAB>text`, поэтому `title` и URI для таких документов не заполняются автоматически.

`/api/benchmarks` и `/api/tasks/*` относятся к локальным демонстрационным задачам. Они работают только при `web.development-tasks.enabled=true`; при этом Web UI должен быть привязан к loopback-host (`127.0.0.1`, `localhost`, `::1` или `[::1]`). Если включить development tasks на внешнем host, приложение завершит запуск с ошибкой. Через `/api/tasks/run/{taskId}` можно запустить только заранее заданные Maven/JMH-задачи, произвольные shell-команды не принимаются.

`POST /api/system/shutdown` используется локальным Web UI для управляемой остановки приложения и также относится к доверенному локальному окружению.

API предназначен для локального доверенного окружения и пока не содержит аутентификации, версионирования и production rate limiting.

## Console UI

Основные команды:

```text
index <document-id> <text>
index-file <positive-threads> <tsv-path>
sources
source-sync <source-id> <positive-threads>
source-status <source-id>
search and <query>
search or <query>
rank <positive-limit> <query>
exact <algorithm-id> <positive-limit> <case-sensitive:true|false> <phrase>
exact-compare <positive-limit> <case-sensitive:true|false> <phrase>
pattern <algorithm-id> <positive-limit> <case-sensitive:true|false> <pattern1,pattern2,...>
pattern-compare <positive-limit> <case-sensitive:true|false> <pattern1,pattern2,...>
context <algorithm-id> <positive-limit> <case-sensitive:true|false> <positive-context-words> <query>
context-compare <positive-limit> <case-sensitive:true|false> <positive-context-words> <query>
similar <algorithm-id> <positive-limit> <min-score>
similar-compare <positive-limit> <min-score>
stats <algorithm-id> <positive-top-terms>
stats-compare <positive-top-terms>
vector <algorithm-id> <positive-limit> <query>
vector-compare <positive-limit> <query>
documents
save
help
exit
```

## Benchmark

Проект содержит JMH-сценарии для сравнения:

- `SortedInvertedIndexAlgorithm`;
- `HashInvertedIndexAlgorithm`;
- `LuceneInvertedIndexAdapter`;
- query-only count и полной материализации результатов;
- Boolean AND и OR;
- full sort и bounded priority queue;
- reused executor и нового executor;
- 1, 2, 4 и 8 worker-потоков.

Сборка benchmark JAR:

```powershell
mvn -pl search-benchmark -am package -DskipTests
```

Запуск всех JMH-сценариев:

```powershell
java -jar .\search-benchmark\target\benchmarks.jar
```

Быстрый профиль в Web UI предназначен для демонстрации и проверки интеграции. Для воспроизводимых выводов следует использовать полный JMH-профиль и фиксировать JVM, оборудование, набор данных, число fork, warmup и measurement iterations.

В финальном контрольном прогоне на синтетическом наборе из 100 000 документов лучший результат получен с двумя worker-потоками: около `2.1×` относительно однопоточного reused-варианта. Четыре и восемь потоков в общем виртуализированном окружении дополнительного ускорения не дали, поэтому число worker-потоков должно подбираться на целевой машине. Полные параметры, ограничения и исходные JSON/log-файлы приведены в [`docs/benchmark-results.md`](docs/benchmark-results.md).

Apache Lucene используется только в модулях сравнения и benchmark. Основной поисковый pipeline работает на собственных реализациях.

Подробнее: [`comparison-lucene/README.md`](comparison-lucene/README.md).

## Тестирование

```powershell
mvn clean verify
```

Агрегированный отчёт JaCoCo после `verify`:

```text
coverage-report/target/site/jacoco-aggregate/index.html
```

CI публикует summary coverage в GitHub Actions и загружает HTML-отчёт как artifact.

Тесты покрывают:

- AND и OR для разных postings;
- обновление существующего документа;
- BM25 и top-k;
- exact phrase search: naive baseline и Boyer-Moore;
- multi-pattern search: naive baseline и Aho-Corasick;
- KWIC/context search;
- similarity search: SimHash и Jaccard baseline;
- corpus statistics: exact baseline и sketch baseline;
- vector search: hashing vector и TF-IDF vector;
- пакетную и параллельную индексацию;
- thread-safety и согласованность состояния;
- binary snapshot и обратную совместимость;
- TSV и Sitemap sources;
- контракты моделей `search-api` и default-поведение `search-spi`;
- discovery, descriptors, зависимости, регистрация и lifecycle в `plugin-management`;
- bootstrap plugin JAR;
- Web API и source sync;
- Lucene adapter.

## CI

Минимальная команда для автоматической проверки pull request или release-ветки:

```powershell
mvn clean verify
```

CI-окружение должно использовать JDK 17. Подготовка `runtime/plugins` требуется для запуска собранного приложения или демонстрационного окружения, но не заменяет основной test lifecycle Maven.

## Слабые стороны и ограничения

### Масштабирование и хранение

- Индекс и repository находятся в памяти процесса.
- Postings используют строковые document ID и стандартные Java-коллекции, что создаёт значительный объектный overhead.
- Нет integer document IDs, сжатых postings, immutable segments и фонового merge.
- Snapshot сохраняется целиком; отсутствуют WAL, журнал транзакций и инкрементальное сохранение.
- При `storage.auto-save=true` большой source sync может многократно переписывать полный snapshot.

### Обновление индекса

- Source sync реализован как upsert, а не как полная замена источника.
- Документы, удалённые из источника, остаются в индексе.
- Нет incremental sync по version, `ETag` или `Last-Modified`.
- Между batch-ами поиск может видеть частично обновлённый источник.
- Нет атомарной публикации нового поколения индекса.

### Анализ текста и качество поиска

- Базовый tokenizer не выполняет stemming, lemmatization и морфологический анализ.
- Нет stop-word filters, synonyms, исправления опечаток и языковых анализаторов.
- В Boolean/BM25-слое нет positional phrase queries, proximity search, fielded search и boosts по полям. Exact phrase search реализован как отдельный режим и сканирует тексты документов напрямую.
- BM25 работает по единому текстовому полю; title и URI используются как метаданные, а не как независимо взвешиваемые поля.
- Snippet строится простым поиском первого подходящего терма и не выполняет полноценное highlighting или выбор лучшего фрагмента.

### Источники документов

- Поддерживаются только TSV и HTML-страницы, перечисленные в Sitemap.
- Sitemap source не является crawler и не переходит по внутренним ссылкам страницы.
- Нет прямой индексации локальных TXT/Markdown-каталогов, PDF, DOCX, PPTX и изображений.
- Качество извлечения HTML зависит от структуры сайта и CSS selector.
- Нет OCR и поиска по визуальному содержимому изображений.

### Безопасность и эксплуатация

- Нет пользователей, аутентификации, ACL и фильтрации результатов по правам доступа.
- Web UI и development tasks рассчитаны на локальное доверенное окружение.
- Сетевой источник имеет allowlist хостов и лимиты, но не позиционируется как полностью hardened механизм для недоверенной конфигурации.
- Нет production monitoring, health checks, метрик, rate limiting, резервного копирования и высокой доступности.
- Plugin JAR загружаются как доверенный код без sandbox-изоляции.

### Ограничения сравнения с Lucene

- Текущее Lucene-сравнение ориентировано прежде всего на Boolean Search и использует адаптер к общему контракту.
- Оно не является полным сравнением собственного BM25 с Lucene `BM25Similarity` на одинаковой схеме анализа текста.
- Синтетический benchmark хорошо сравнивает отдельные операции, но не полностью отражает end-to-end нагрузку реального корпоративного поиска.
- Результаты быстрого Web-профиля не должны использоваться как окончательные научные измерения.

## План развития

- Local directory source для TXT, Markdown и HTML.
- Apache Tika для PDF, DOCX, PPTX, RTF и ODT.
- Incremental sync и удаление устаревших документов.
- Website crawler с ограничением доменов, глубины и скорости обхода.
- Улучшенные snippets и highlighting.
- Search-as-you-type: подсказки продолжения запроса по введённому префиксу на основе термов корпуса.
- Фильтры по источнику, типу документа, дате и подразделению.
- Морфология, synonyms и typo tolerance.
- Метрики качества поиска: Precision@K, Recall@K и NDCG.
- Аутентификация и ACL для корпоративных документов.
- Positional index для phrase/proximity search и KWIC-контекстов.
- Integer document IDs, immutable segments и сжатые postings.
- Кеширование результатов частых запросов с инвалидацией по версии индекса и фоновым прогревом после индексации.
- Semantic/vector search, hybrid retrieval и RAG-ответы с цитированием источников.
- Production deployment, monitoring и восстановление после сбоев.

## Дополнительная документация

- [`docs/search-modes.md`](docs/search-modes.md) — сводная карта поисковых режимов, алгоритмов и связи с курсом;
- [`docs/demo-guide.md`](docs/demo-guide.md) — пошаговый demo-сценарий для Console UI, Web UI и HTTP API;
- [`docs/benchmark-and-quality-plan.md`](docs/benchmark-and-quality-plan.md) — методика benchmark и оценки качества поисковых режимов;
- [`docs/benchmark-results.md`](docs/benchmark-results.md) — условия запусков и результаты JMH;
- [`benchmark-results/`](benchmark-results/) — исходные JSON, логи JMH и снимок окружения;
- [`docs/large-dataset-benchmarks.md`](docs/large-dataset-benchmarks.md) — методика измерений на 50 000 и 100 000 документов;
- [`docs/github-actions-ci.md`](docs/github-actions-ci.md) — настройка CI через GitHub Actions;
- [`docs/production-roadmap.md`](docs/production-roadmap.md) — план развития в сторону корпоративного поиска;
- [`docs/exact-search.md`](docs/exact-search.md) — exact phrase search и сравнение naive/Boyer-Moore;
- [`docs/multi-pattern-search.md`](docs/multi-pattern-search.md) — поиск множества шаблонов и Aho-Corasick;
- [`docs/document-preview.md`](docs/document-preview.md) — компактный список документов в Web UI;
- [`docs/context-search.md`](docs/context-search.md) — KWIC/context search;
- [`docs/similarity-search.md`](docs/similarity-search.md) — похожие документы, SimHash и Jaccard baseline;
- [`docs/corpus-statistics.md`](docs/corpus-statistics.md) — статистика корпуса, HyperLogLog и Count-Min Sketch;
- [`docs/vector-search.md`](docs/vector-search.md) — векторный поиск и подготовка к semantic search;
- [`comparison-lucene/README.md`](comparison-lucene/README.md) — устройство Lucene adapter и режимы сравнения;
- [`scripts/README.md`](scripts/README.md) — runtime, Console demo, demo поисковых режимов, FineWiki и TSV-наборы;
- [`config/README.md`](config/README.md) — назначение конфигурационных профилей и snapshot-файлов.
