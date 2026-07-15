# Production roadmap

Текущая система является сильным инженерным прототипом, но не production search platform. Переход к production зависит от цели продукта.

## Два возможных пути

### Путь A — специализированный embedded search

Подходит, если:

- коллекция ограничена;
- приложение работает на одном узле;
- допустима загрузка индекса в память;
- обновления выполняются пакетами;
- нужна глубокая кастомизация алгоритмов.

В этом случае можно развивать существующий custom index.

### Путь B — общий production search

Для реального продукта с постоянными обновлениями и длительным хранением рекомендуется сохранить API, SPI, plugin management и UI, но заменить внутреннее хранение на Lucene-backed плагины.

Это быстрее и надёжнее, чем самостоятельно реализовывать:

- disk-based immutable segments;
- компрессию posting lists;
- удаление и обновление;
- segment merge;
- crash recovery;
- near-real-time readers;
- конкурентный writer;
- memory mapping;
- сложные анализаторы и query syntax.

## P0 — обязательные изменения

### 1. Надёжность данных

- versioned snapshot format;
- checksum каждого файла;
- write-ahead log или Lucene commit model;
- crash recovery после остановки во время индексации;
- резервное копирование и проверка восстановления;
- отдельные операции add, update и delete;
- защита от повреждённых и несовместимых snapshot;
- атомарное переключение поколений индекса.

### 2. Disk-based index

Текущая модель хранит документы, термы и индексы в heap. Для роста коллекции нужны:

- immutable disk segments;
- compressed posting lists;
- хранение term dictionary на диске;
- ограниченные caches;
- background merge;
- memory-mapped чтение или Lucene Directory.

### 3. Конкурентная индексация

Глобальный write lock прост и корректен, но блокирует поиск при применении batch.

Production-вариант должен использовать:

- snapshot isolation;
- copy-on-write поколения;
- отдельный writer;
- атомарную публикацию нового reader;
- bounded queues и backpressure;
- таймауты и отмену долгих операций.

### 4. Безопасность

- удалить development task API из production distribution;
- authentication и authorization;
- TLS через reverse proxy или встроенный server;
- rate limiting;
- request size и time limits;
- validation и безопасные error responses;
- audit log;
- CSP и security headers;
- signed/trusted plugin repository;
- запрет загрузки произвольных JAR;
- dependency and container vulnerability scanning.

### 5. Стабильный API

- `/api/v1`;
- JSON request/response models;
- OpenAPI specification;
- единый формат ошибок;
- pagination tokens или стабильные cursors;
- idempotency для ingestion;
- compatibility policy;
- client SDK или documented curl/PowerShell examples.

### 6. Observability

- structured JSON logs;
- request ID и correlation ID;
- Micrometer metrics;
- indexing duration и throughput;
- query p50/p95/p99;
- heap, GC, queue depth и active workers;
- health, readiness и liveness endpoints;
- distributed tracing при интеграции с другими сервисами;
- alerts и dashboards.

### 7. Packaging и deployment

- один versioned distribution;
- Docker image;
- non-root user;
- environment-based configuration;
- secrets outside repository;
- graceful shutdown с bounded timeout;
- systemd/Kubernetes manifests;
- CI/CD pipeline;
- SBOM;
- reproducible build;
- release notes и rollback procedure.

## P1 — качество поиска

- поля документа: title, body, tags, date, tenant;
- field boosts;
- filters и facets;
- phrase queries;
- prefix и wildcard queries;
- fuzzy matching и typo tolerance;
- stop words;
- stemming/lemmatization;
- language-specific analyzers;
- synonyms;
- highlighting;
- query parser;
- relevance judgments и NDCG/MRR/Recall@K;
- explain API для scoring.

## P2 — масштабирование

- горизонтальное sharding;
- replication;
- leader election или managed coordination;
- multi-tenancy;
- tenant quotas;
- rebalance;
- rolling upgrades;
- cross-version index compatibility;
- disaster recovery;
- geo-replication при необходимости.

## Тестовая стратегия production-уровня

- unit и property-based tests;
- contract tests для каждого SPI;
- plugin compatibility tests;
- real HTTP end-to-end tests;
- concurrent read/write tests;
- load tests;
- soak tests на несколько часов;
- fault injection;
- process kill во время commit;
- corrupted snapshot tests;
- disk full и permission failures;
- security tests;
- backup/restore drills;
- upgrade/downgrade tests.

## Минимальный production milestone

Практичный первый production milestone:

1. Lucene-backed storage/index plugin.
2. Add/update/delete API.
3. Versioned JSON API.
4. Authentication behind reverse proxy.
5. Development tasks removed.
6. Metrics, health and structured logs.
7. Docker distribution.
8. HTTP E2E, load and restart tests.
9. Backup and restore procedure.
10. Defined SLO for indexing and search latency.

После этого систему можно использовать как внутренний single-node search service. Sharding и replication нужны только при доказанной необходимости.
