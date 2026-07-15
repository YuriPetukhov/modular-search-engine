# Профили конфигурации

Файлы из этого каталога передаются первым аргументом в `de.yuripetukhov.search.application.Main`.

Перед запуском любого профиля через Maven или IntelliJ IDEA нужно подготовить `runtime/plugins`:

```powershell
.\scripts\prepare-runtime.ps1
```

`mvn exec:java` не копирует plugin JAR автоматически. Если каталог `runtime/plugins` отсутствует или содержит старые JAR, приложение не сможет найти настроенные компоненты.

## Профили

| Файл | Entrypoint | Источник | Порт | Snapshot | Назначение |
|---|---:|---|---:|---|---|
| `application.properties` | `web` | `sample-tsv` | `8080` | `data/search-index.bin` | Основной Web UI demo-профиль с небольшим TSV-файлом |
| `application-console.properties` | `console` | `sample-tsv` | — | `data/search-index.bin` | Console UI demo-профиль с тем же sample TSV |
| `application-sitemap-mkdocs.properties` | `web` | `mkdocs-site` | `8080` | `data/mkdocs-sitemap-search-index.bin` | Публичный Sitemap demo-профиль для Web UI |
| `application-sitemap-example.properties` | `console` | `docs-site` placeholder | — | `data/sitemap-example-search-index.bin` | Шаблон для собственного Sitemap-источника |
| `application-sitemap-local.properties` | `web` | `docs-site` placeholder | `8080` | `data/sitemap-local-search-index.bin` | Локальный рабочий профиль разработчика; перед запуском нужно заменить URL |
| `application-web-test.properties` | `web` | нет | `8081` | `data/test-search-index.bin` | Ручной test-profile для Web UI на отдельном порту |
| `application-finewiki.properties` | `console` | импорт через `index-file` | — | `data/finewiki-de-10000.bin` | Workflow для большого TSV-набора и benchmark-проверок |

`application.properties` и `application-console.properties` намеренно используют один snapshot `data/search-index.bin`, потому что оба профиля работают с демонстрационным `sample-tsv`. При чередовании Web UI и Console UI на одной машине нужно явно сохранять изменения (`save` в Console UI или кнопка сохранения в Web UI) либо задать разный `storage.path`, чтобы индексы не смешивались.

## Общие bindings

Большинство профилей повторяют один и тот же набор component bindings. Это сделано явно, потому что в проекте намеренно не используется механизм `include` для конфигураций:

```properties
plugins.directory=runtime/plugins
search.service.id=basic-search
analysis.service.id=basic-text-analysis
tokenizer.algorithm.id=basic-tokenizer
batch.indexing.algorithm.id=parallel-segments
index.algorithm.id=sorted-inverted-index
ranking.index.id=term-statistics-index
ranking.algorithm.id=bm25
# Optional BM25 tuning. If omitted, k1=1.2 and b=0.75 are used.
# ranking.bm25.k1=1.2
# ranking.bm25.b=0.75
topk.algorithm.id=bounded-priority-queue
storage.store.id=binary-snapshot

# Optional safety limits for binary snapshot loading.
# If omitted, safe defaults are used.
storage.binary.max-documents=10000000
storage.binary.max-terms-per-document=10000000
storage.binary.max-string-bytes=67108864

exact.search.service.id=basic-exact-search
exact.search.algorithms=naive-exact-search,boyer-moore-exact-search
exact.search.default-algorithm.id=boyer-moore-exact-search
pattern.search.service.id=basic-multi-pattern-search
pattern.search.algorithms=naive-multi-pattern-search,aho-corasick-multi-pattern-search
pattern.search.default-algorithm.id=aho-corasick-multi-pattern-search
context.search.service.id=basic-context-search
context.search.algorithms=naive-exact-search,boyer-moore-exact-search
context.search.default-algorithm.id=boyer-moore-exact-search
similarity.search.service.id=basic-similarity-search
similarity.search.algorithms=simhash-document-similarity,jaccard-token-similarity
similarity.search.default-algorithm.id=simhash-document-similarity
statistics.corpus.service.id=basic-corpus-statistics
statistics.corpus.algorithms=exact-corpus-statistics,sketch-corpus-statistics
statistics.corpus.default-algorithm.id=exact-corpus-statistics
vector.search.service.id=basic-vector-search
vector.search.algorithms=hashing-vector-search,tfidf-vector-search
vector.search.default-algorithm.id=hashing-vector-search
```

Свойство `application.entrypoint.id` выбирает интерфейс приложения:

```properties
application.entrypoint.id=web
application.entrypoint.id=console
```

`web` запускает Web mode: HTML-интерфейс и локальный HTTP API. `console` запускает интерактивный CLI.

Binary snapshot safety limits (`storage.binary.max-documents`, `storage.binary.max-terms-per-document`, `storage.binary.max-string-bytes`) ограничивают объём данных, который loader готов прочитать из snapshot-файла. Эти параметры не меняют бинарный формат snapshot и нужны только как защита от повреждённых или слишком больших файлов. Если свойства не заданы, используются безопасные значения по умолчанию.

BM25 tuning settings (`ranking.bm25.k1`, `ranking.bm25.b`) задают гиперпараметры ranking plugin `bm25`. Параметр `k1` управляет насыщением term frequency: чем выше значение, тем слабее ограничивается рост score при повторении терма в документе. Параметр `b` управляет нормализацией длины документа: `0.0` отключает штраф за длину, `1.0` применяет полную нормализацию относительно средней длины корпуса. Если свойства не заданы, используются стандартные значения `1.2` и `0.75`. Эти параметры влияют только на ranked search и не меняют boolean search или snapshot format.

Exact search settings подключают дополнительный режим точного поиска фразы. `naive-exact-search` используется как baseline, а `boyer-moore-exact-search` — как оптимизированный вариант для сравнения в Web UI и Console UI.

Pattern search settings подключают поиск множества шаблонов. `naive-multi-pattern-search` проверяет каждый шаблон отдельно, а `aho-corasick-multi-pattern-search` строит автомат Ахо-Корасика и ищет все шаблоны за один проход по тексту.

Context search settings подключают KWIC/context search. Режим использует те же алгоритмы точного поиска (`naive-exact-search` и `boyer-moore-exact-search`), но возвращает не только документ, а левый и правый контекст найденного употребления.

Similarity search settings подключают поиск похожих документов. `simhash-document-similarity` строит компактную fingerprint-подпись документа и сравнивает пары по расстоянию Хэмминга; `jaccard-token-similarity` используется как точный baseline по множествам токенов.

Corpus statistics settings подключают статистику корпуса. `exact-corpus-statistics` считает точный частотный словарь, а `sketch-corpus-statistics` использует HyperLogLog для оценки числа уникальных термов и Count-Min Sketch для приблизительных частот.

Vector search settings подключают подготовительный режим для будущего semantic search. Используются локальные лексические векторы: `hashing-vector-search` и `tfidf-vector-search`. Это не внешний LLM/embedding API, а самостоятельная алгоритмическая ветка для сравнения retrieval-подходов.

## Sitemap-профили

`application-sitemap-mkdocs.properties` — рекомендуемый публичный demo-профиль. Он использует:

```properties
document.source.mkdocs-site.content-selector=[role=main]
```

Этот selector важен для классической темы MkDocs. На других сайтах основной контент может находиться в `main`, `article`, `.content` или другом элементе. Неправильный `content-selector` может привести к пустым или зашумлённым документам.

`application-sitemap-example.properties` — это шаблон, а не готовый demo-профиль. Перед использованием нужно заменить оба свойства:

```properties
document.source.docs-site.url=https://docs.example.org/sitemap.xml
document.source.docs-site.allowed-hosts=docs.example.org
```

на сайт, который принадлежит вам или который разрешено индексировать.
