# KWIC / context search

KWIC / context search добавляет ещё один режим поиска: **context search** или **KWIC** (*keyword in context*).

Этот режим не заменяет BM25, exact search или Aho-Corasick. Его задача другая: показать, **как найденное слово или фраза употребляется в тексте**. Это полезно для корпусного анализа, терминологических исследований и будущей работы с PDF-журналами.

## Идея

Обычный exact search отвечает на вопрос:

```text
Где встречается точная строка?
```

Context search отвечает на вопрос:

```text
В каком контексте употребляется слово или фраза?
```

Для каждого совпадения возвращается:

- документ;
- смещения `startOffset` и `endOffset`;
- левый контекст;
- найденное совпадение;
- правый контекст;
- краткий snippet.

## Алгоритмы

Режим использует алгоритмы точного поиска из exact phrase search:

- `naive-exact-search`;
- `boyer-moore-exact-search`.

Таким образом, можно сравнивать не только поиск одной фразы, но и поиск контекстов, построенный поверх разных exact matching algorithms.

## HTTP API

```text
POST /api/search/context
POST /api/search/context/compare
```

Form fields:

```text
query=configuration
algorithmId=boyer-moore-exact-search
limit=50
contextWords=6
caseSensitive=false
```

## Console UI

```text
context boyer-moore-exact-search 50 false 6 configuration
context naive-exact-search 50 false 6 configuration
context-compare 50 false 6 configuration
```

## Место в архитектуре

KWIC / context search показывает, что plugin-система поддерживает не только новый индекс или ranking algorithm, но и новый **режим retrieval** с собственной формой результата.

Текущая линия развития теперь выглядит так:

```text
BM25 Search              — релевантные документы по термам
Exact Phrase Search      — точное вхождение одной фразы
Aho-Corasick Search      — поиск множества шаблонов
Context / KWIC Search    — употребления слова или фразы в контексте
```
