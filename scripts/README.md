# Scripts

Каталог `scripts` содержит вспомогательные PowerShell-скрипты для подготовки runtime, автоматической демонстрации Console UI, генерации тестовых наборов, демонстрации API поисковых режимов и преобразования FineWiki CSV в TSV-формат проекта.

## `prepare-runtime.ps1`

Собирает проект и подготавливает каталог `runtime/plugins` для локального запуска приложения.

```powershell
.\scripts\prepare-runtime.ps1
```

По умолчанию скрипт выполняет:

```powershell
mvn clean verify
```

Затем он очищает старые plugin JARs в `runtime/plugins` и копирует туда актуальные плагины:

- search service;
- tokenizer и text analysis;
- inverted index implementations;
- ranking и top-k;
- exact phrase search, multi-pattern search, context search, similarity search, corpus statistics и vector search;
- binary snapshot storage;
- TSV и Sitemap document sources;
- Console UI и Web UI.

Для более быстрого локального прогона без тестов можно использовать:

```powershell
.\scripts\prepare-runtime.ps1 -SkipTests
```

Скрипт нужно запускать перед стартом приложения через Maven или IntelliJ IDEA, а также после любого изменения plugin-кода. `mvn exec:java` сам не обновляет `runtime/plugins`.


## `console-demo.ps1`

Автоматический сценарий для Console UI. Скрипт сам запускает `search-application` с профилем `config/application-console.properties` и последовательно выполняет демонстрационные команды: просмотр документов, Boolean search, ranked search, exact search, multi-pattern search, context search, similarity search, corpus statistics, vector search и сохранение snapshot. Отдельно поднимать приложение не нужно.

```powershell
.\scripts\prepare-runtime.ps1
.\scripts\console-demo.ps1
```

Другой профиль:

```powershell
.\scripts\console-demo.ps1 -Config "config/application-console.properties"
```

Без паузы между командами:

```powershell
.\scripts\console-demo.ps1 -DelaySeconds 0
```


## `search-modes-api-demo.ps1`

Запускает последовательность HTTP API-запросов для демонстрации поисковых режимов. Скрипт не стартует приложение и не выполняет source sync: Web UI должен уже работать, а корпус должен быть проиндексирован.

```powershell
.\scripts\search-modes-api-demo.ps1
```

С другим адресом Web UI:

```powershell
.\scripts\search-modes-api-demo.ps1 -BaseUrl "http://127.0.0.1:8081"
```

Скрипт сначала вызывает `GET /api/status`, затем Boolean AND/OR, ranked search, exact phrase search, Aho-Corasick multi-pattern search, KWIC/context search, SimHash similarity, corpus statistics и vector search.

## `generate-benchmark-dataset.ps1`

Генерирует синтетический TSV-набор для индексации и benchmark-экспериментов.

```powershell
.\scripts\generate-benchmark-dataset.ps1 `
  -DocumentCount 100000 `
  -OutputPath ".\data\benchmark-100000.tsv" `
  -TermsPerDocument 60 `
  -VocabularySize 2000
```

Выходной формат:

```text
document-id<TAB>text
```

Генерация детерминированная, поэтому одинаковые параметры дают воспроизводимый набор документов.

## FineWiki CSV → TSV workflow

`application-finewiki.properties` — Console UI профиль для большого TSV-набора. Типовой порядок работы:

```powershell
.\scripts\convert-finewiki-csv-to-tsv.ps1 `
  -InputPath "C:\path\finewiki_de_pairs_10000.csv" `
  -OutputPath ".\data\finewiki-de-10000.tsv" `
  -IncludeTitle

.\scripts\prepare-runtime.ps1

mvn -pl search-application exec:java "-Dexec.args=config/application-finewiki.properties"
```

Затем в Console UI:

```text
index-file 8 data/finewiki-de-10000.tsv
save
```

## Проверка заголовков CSV

```powershell
$path = "C:\path\finewiki_de_pairs_10000.csv"

Get-Content $path -Encoding UTF8 -TotalCount 3

Import-Csv $path -Encoding UTF8 |
    Select-Object -First 2 |
    Format-List *
```

Если разделитель `;`:

```powershell
Import-Csv $path -Delimiter ';' -Encoding UTF8 |
    Select-Object -First 2 |
    Format-List *
```

## `convert-finewiki-csv-to-tsv.ps1`

Преобразует CSV в TSV-формат Modular Search Engine:

```text
document-id<TAB>text
```

Пример:

```powershell
.\scripts\convert-finewiki-csv-to-tsv.ps1 `
  -InputPath "C:\path\finewiki_de_pairs_10000.csv" `
  -OutputPath ".\data\finewiki-de-10000.tsv" `
  -IncludeTitle
```

Скрипт поддерживает распространённые схемы одного документа и пар:

```text
id,text
id,title,text
id1,text1,id2,text2
left_id,left_text,right_id,right_text
source_id,source_text,target_id,target_text
```

Если в парном наборе нет ID, стабильный ID создаётся из SHA-256 текста. Повторяющиеся документы удаляются по ID.
