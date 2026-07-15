# Multi-pattern search and Aho-Corasick

Multi-pattern search добавляет отдельный режим поиска множества шаблонов. Он не заменяет Boolean Search, BM25 и exact phrase search, а показывает ещё один класс алгоритмической задачи: найти набор слов или фраз в коллекции документов.

## Зачем нужен этот режим

Обычный exact phrase search ищет одну строку. Multi-pattern search получает список шаблонов и ищет их все.

Это полезно для сценариев:

- поиск словаря терминов в корпусе документов;
- терминологический анализ PDF/HTML-коллекции;
- поиск нескольких ключевых слов за один запуск;
- подготовка к KWIC/context search по словарю;
- демонстрация алгоритма Ахо-Корасика из курса алгоритмов.

Пример списка шаблонов:

```text
configuration
theme
plugin
navigation
```

## Реализации

В модуле `multi-pattern-search-plugin` зарегистрированы два алгоритма:

| ID | Идея |
|---|---|
| `naive-multi-pattern-search` | для каждого шаблона отдельно проверяет все возможные позиции в тексте |
| `aho-corasick-multi-pattern-search` | строит trie с failure-ссылками и ищет все шаблоны за один проход по тексту |

Обе реализации решают одну и ту же задачу и должны возвращать одинаковые совпадения. Это позволяет сравнивать baseline и оптимизированный алгоритм.

## Почему это не оптимизация BM25

BM25 оценивает релевантность документов по статистике термов запроса. Aho-Corasick решает другую задачу: найти все буквальные вхождения набора шаблонов.

Поэтому multi-pattern search — это не ускорение ranked search. Это дополнительный режим поиска, который работает рядом с BM25 и exact phrase search.

## Как работает Aho-Corasick

Алгоритм строит автомат по всем шаблонам:

1. Добавляет шаблоны в trie.
2. Строит failure-ссылки для перехода при несовпадении.
3. Один раз проходит по тексту.
4. При достижении terminal/output-состояний фиксирует найденные шаблоны.

В отличие от naive-подхода, где текст фактически просматривается отдельно для каждого шаблона, Aho-Corasick позволяет искать много шаблонов одновременно.

## Web UI

В разделе **Поиск** появилась форма **Поиск множества шаблонов**. Она поддерживает:

- ввод шаблонов по одному на строку или через запятую;
- выбор алгоритма;
- limit по числу возвращаемых совпадений;
- case-sensitive режим;
- сравнение naive и Aho-Corasick на одном наборе шаблонов.

## HTTP API

```text
POST /api/search/patterns
POST /api/search/patterns/compare
```

Поля формы:

```text
patterns       шаблоны по одному на строку или через запятую
algorithmId    naive-multi-pattern-search или aho-corasick-multi-pattern-search
limit          максимум возвращаемых совпадений
caseSensitive  true/false
```

`/api/search/patterns/compare` игнорирует `algorithmId` и запускает все настроенные multi-pattern search algorithms.

## Console UI

```text
pattern <algorithm-id> <positive-limit> <case-sensitive:true|false> <pattern1,pattern2,...>
pattern-compare <positive-limit> <case-sensitive:true|false> <pattern1,pattern2,...>
```

Примеры:

```text
pattern aho-corasick-multi-pattern-search 50 false configuration,theme,plugin
pattern-compare 50 false configuration,theme,plugin
```

## Конфигурация

```properties
pattern.search.service.id=basic-multi-pattern-search
pattern.search.algorithms=naive-multi-pattern-search,aho-corasick-multi-pattern-search
pattern.search.default-algorithm.id=aho-corasick-multi-pattern-search
```

## Ограничения

- Поиск выполняется по исходному тексту документов, а не по токенам инвертированного индекса.
- Пока нет page-level offsets для PDF и нет отдельной модели `DocumentChunk`.
- Алгоритм ищет буквальные совпадения шаблонов, а не смысловую близость.
- Для морфологии немецкого и английского языков в будущем потребуется analyzer layer: лемматизация, stemming, compound splitting, synonyms.

## Дальнейшее развитие

Следующий естественный этап — KWIC/context search. Он позволит показывать контексты употребления найденных слов и будет особенно полезен для корпуса PDF-журналов на немецком и английском языках.
