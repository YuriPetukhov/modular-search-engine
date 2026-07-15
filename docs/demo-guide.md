# Демонстрационный сценарий

Этот сценарий нужен для быстрой проверки поисковых режимов на одном небольшом корпусе. Удобнее всего использовать профиль MkDocs, потому что он загружает реальные HTML-страницы из публичного Sitemap и заполняет title/URI.

## 1. Подготовка runtime

```powershell
.\scripts\prepare-runtime.ps1
```

Быстрый вариант без тестов:

```powershell
.\scripts\prepare-runtime.ps1 -SkipTests
```

## 2. Запуск Web UI

```powershell
mvn -pl search-application exec:java "-Dexec.args=config/application-sitemap-mkdocs.properties"
```

Открыть:

```text
http://127.0.0.1:8080
```

На вкладке **Sources** запустить sync для `mkdocs-site`.

Ожидаемый небольшой demo-корпус: около 19 документов. Число страниц может измениться, если сайт MkDocs обновится.

## 3. Быстрая проверка одной командой

После запуска Web UI и синхронизации источника можно сразу выполнить полный demo-набор API-запросов по поисковым режимам:

```powershell
.\scripts\search-modes-api-demo.ps1
```

Скрипт начинает с `GET /api/status`, поэтому сразу видно, что сервер отвечает и что в индексе есть документы (`documentCount > 0`). Затем он запускает Boolean AND/OR, BM25, exact phrase, multi-pattern, KWIC/context, similarity, corpus statistics и vector search.

Если Web UI запущен на другом порту:

```powershell
.\scripts\search-modes-api-demo.ps1 -BaseUrl "http://127.0.0.1:8081"
```

Ниже приведены отдельные inline-команды для ручной проверки каждого режима.

## 4. Проверка классического поиска

В Web UI:

```text
configuration
plugins
theme
navigation
```

Через API сначала удобно проверить состояние сервера:

```powershell
Invoke-RestMethod `
  -Method Get `
  -Uri "http://127.0.0.1:8080/api/status"
```

Boolean AND/OR:

```powershell
$body = @{
  query = "configuration file"
  mode = "AND"
}

Invoke-RestMethod `
  -Method Post `
  -Uri "http://127.0.0.1:8080/api/search/boolean" `
  -ContentType "application/x-www-form-urlencoded" `
  -Body $body
```

BM25 ranked search:

```powershell
$body = @{
  query = "configuration"
  limit = "10"
}

Invoke-RestMethod `
  -Method Post `
  -Uri "http://127.0.0.1:8080/api/search/ranked" `
  -ContentType "application/x-www-form-urlencoded" `
  -Body $body
```

## 5. Exact phrase search — Boyer-Moore

```powershell
$body = @{
  query = "configuration file"
  algorithmId = "boyer-moore-exact-search"
  limit = "10"
  caseSensitive = "false"
}

Invoke-RestMethod `
  -Method Post `
  -Uri "http://127.0.0.1:8080/api/search/exact" `
  -ContentType "application/x-www-form-urlencoded" `
  -Body $body
```

Сравнение naive и Boyer-Moore:

```powershell
$body = @{
  query = "configuration file"
  limit = "10"
  caseSensitive = "false"
}

Invoke-RestMethod `
  -Method Post `
  -Uri "http://127.0.0.1:8080/api/search/exact/compare" `
  -ContentType "application/x-www-form-urlencoded" `
  -Body $body
```

## 6. Multi-pattern search — Aho-Corasick

```powershell
$body = @{
  patterns = "configuration`ntheme`nplugin`nnavigation"
  algorithmId = "aho-corasick-multi-pattern-search"
  limit = "50"
  caseSensitive = "false"
}

Invoke-RestMethod `
  -Method Post `
  -Uri "http://127.0.0.1:8080/api/search/patterns" `
  -ContentType "application/x-www-form-urlencoded" `
  -Body $body
```

Сравнение naive и Aho-Corasick:

```powershell
$body = @{
  patterns = "configuration`ntheme`nplugin`nnavigation"
  limit = "50"
  caseSensitive = "false"
}

Invoke-RestMethod `
  -Method Post `
  -Uri "http://127.0.0.1:8080/api/search/patterns/compare" `
  -ContentType "application/x-www-form-urlencoded" `
  -Body $body
```

## 7. Context / KWIC search

```powershell
$body = @{
  query = "configuration"
  algorithmId = "boyer-moore-exact-search"
  limit = "50"
  contextWords = "6"
  caseSensitive = "false"
}

Invoke-RestMethod `
  -Method Post `
  -Uri "http://127.0.0.1:8080/api/search/context" `
  -ContentType "application/x-www-form-urlencoded" `
  -Body $body
```

## 8. Similarity search — SimHash

```powershell
$body = @{
  algorithmId = "simhash-document-similarity"
  minScore = "0.80"
  limit = "50"
}

Invoke-RestMethod `
  -Method Post `
  -Uri "http://127.0.0.1:8080/api/search/similar" `
  -ContentType "application/x-www-form-urlencoded" `
  -Body $body
```

Если результатов мало, можно снизить порог:

```text
minScore = 0.70
minScore = 0.60
```

## 9. Corpus statistics — HyperLogLog + Count-Min Sketch

```powershell
$body = @{
  algorithmId = "sketch-corpus-statistics"
  topTerms = "20"
}

Invoke-RestMethod `
  -Method Post `
  -Uri "http://127.0.0.1:8080/api/statistics/corpus" `
  -ContentType "application/x-www-form-urlencoded" `
  -Body $body
```

Сравнение exact и sketch:

```powershell
$body = @{
  topTerms = "20"
}

Invoke-RestMethod `
  -Method Post `
  -Uri "http://127.0.0.1:8080/api/statistics/corpus/compare" `
  -ContentType "application/x-www-form-urlencoded" `
  -Body $body
```

## 10. Vector search baseline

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

Сравнение hashing vector и TF-IDF vector:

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

## 11. Console UI

### Автоматический demo

```powershell
.\scripts\prepare-runtime.ps1
.\scripts\console-demo.ps1
```

Сценарий автоматически выполняет основные Console UI команды для проверки классического поиска и дополнительных search modes.

### Ручные команды

Для Console UI нужен профиль `application-console.properties` или другой console-профиль с теми же plugin bindings.

```text
exact boyer-moore-exact-search 20 false binary snapshot
exact-compare 20 false search engine
pattern aho-corasick-multi-pattern-search 50 false configuration,theme,plugin,navigation
pattern-compare 50 false configuration,theme,plugin,navigation
context boyer-moore-exact-search 50 false 6 configuration
context-compare 50 false 6 configuration
similar simhash-document-similarity 50 0.80
similar-compare 50 0.80
stats exact-corpus-statistics 20
stats-compare 20
vector hashing-vector-search 20 how to configure plugins
vector-compare 20 how to configure plugins
```

## 12. Фиксация результатов проверки

Для воспроизводимой ручной проверки фиксируются:

```text
- число документов в корпусе;
- какой режим запускался;
- какие алгоритмы сравнивались;
- elapsedMillis;
- hitCount или matchedPairCount;
- короткое объяснение, почему результаты разных режимов отличаются.
```

Важно не делать вывод, что один режим всегда лучше другого. Exact, Aho-Corasick, BM25, SimHash, Count-Min Sketch и vector search отвечают на разные вопросы.
