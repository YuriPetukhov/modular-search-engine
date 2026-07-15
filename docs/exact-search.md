# Exact phrase search

Exact phrase search добавляет в проект отдельный режим точного поиска фразы. Он не заменяет Boolean Search и BM25, а показывает другой класс задачи: найти буквальное вхождение строки в текстах документов.

## Зачем нужен этот режим

Классический поиск проекта работает по термам: текст и запрос разбиваются на токены, затем используется инвертированный индекс и BM25. Exact phrase search ищет исходную строку как последовательность символов.

Это удобно для сценариев:

- поиск точной цитаты;
- поиск точного выражения в PDF/HTML-корпусе;
- демонстрация алгоритмов поиска подстроки из курса;
- сравнение простого baseline с алгоритмом Бойера-Мура.

## Реализации

В модуле `exact-text-search-plugin` зарегистрированы два алгоритма:

| ID | Идея |
|---|---|
| `naive-exact-search` | проверяет совпадение фразы с каждой возможной позиции текста |
| `boyer-moore-exact-search` | использует таблицу последнего вхождения символа и сдвигает шаблон при несовпадении |

Обе реализации решают одну и ту же задачу и возвращают одинаковые позиции совпадений. Поэтому их можно сравнивать по времени выполнения на одном наборе документов.

## Почему это не оптимизация BM25

BM25 отвечает на вопрос: какие документы статистически релевантны термам запроса. Exact phrase search отвечает на другой вопрос: где в тексте буквально встречается заданная строка.

Поэтому exact phrase search — это не ускорение существующего ranked search, а дополнительный поисковый режим. При этом внутри самого режима есть baseline и оптимизированная реализация.

## Web UI

В разделе **Поиск** появилась форма **Exact phrase**. Она поддерживает:

- выбор алгоритма;
- limit по числу возвращаемых совпадений;
- case-sensitive режим;
- сравнение naive и Boyer-Moore на одном запросе.

## HTTP API

```text
POST /api/search/exact
POST /api/search/exact/compare
```

Поля формы:

```text
query          точная фраза
algorithmId    naive-exact-search или boyer-moore-exact-search
limit          максимум возвращаемых совпадений
caseSensitive  true/false
```

`/api/search/exact/compare` игнорирует `algorithmId` и запускает все настроенные exact search algorithms.

## Console UI

```text
exact <algorithm-id> <positive-limit> <case-sensitive:true|false> <phrase>
exact-compare <positive-limit> <case-sensitive:true|false> <phrase>
```

Примеры:

```text
exact boyer-moore-exact-search 20 false binary snapshot
exact-compare 20 false search engine
```

## Конфигурация

```properties
exact.search.service.id=basic-exact-search
exact.search.algorithms=naive-exact-search,boyer-moore-exact-search
exact.search.default-algorithm.id=boyer-moore-exact-search
```

## Ограничения

- Поиск выполняется прямым сканированием текстов документов, а не через positional index.
- Результаты ограничены document-level repository; page-level и PDF offsets появятся только после поддержки PDF/local corpus.
- Это точный поиск строки, а не semantic search и не поиск по смыслу.

## Дальнейшее развитие

Следующий логичный этап — positional index и KWIC-поиск. Тогда система сможет хранить позиции термов и быстро показывать контексты употребления слов без полного сканирования текста каждого документа.
