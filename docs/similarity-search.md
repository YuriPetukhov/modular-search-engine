# Поиск похожих документов

`Similarity search` добавляет отдельный режим поиска похожих документов. Он не заменяет BM25,
Boolean Search, Exact Search, Aho-Corasick или KWIC. Это другой тип задачи:
найти пары документов, которые похожи друг на друга.

## Зачем это нужно

Режим полезен для:

- поиска дублей и почти дублей;
- проверки повторяющихся страниц сайта;
- будущего PDF-корпуса, где могут встречаться переиздания, версии одной статьи
  или тексты с большим пересечением;
- демонстрации алгоритмов из курса: SimHash и сравнение множеств.

## Реализации

### `jaccard-token-similarity`

Baseline-алгоритм. Документ превращается в множество нормализованных токенов,
после чего считается Jaccard similarity:

```text
score = |A ∩ B| / |A ∪ B|
```

Такой подход точный и простой для объяснения, но для всех пар документов требует
сравнения множеств.

### `simhash-document-similarity`

Алгоритм строит 64-битную SimHash-подпись документа. Похожие тексты обычно дают
похожие подписи, а различие измеряется расстоянием Хэмминга:

```text
score = 1 - hammingDistance(signature1, signature2) / 64
```

Это приближённый подход. Он не доказывает идентичность документов, но хорошо
подходит как быстрый fingerprint для поиска кандидатов на похожесть.

## HTTP API

```text
POST /api/search/similar
POST /api/search/similar/compare
```

Form-поля:

```text
algorithmId = simhash-document-similarity | jaccard-token-similarity
minScore    = число от 0.0 до 1.0
limit       = максимальное число пар
```

Пример PowerShell:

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

Сравнение алгоритмов:

```powershell
$body = @{
  minScore = "0.80"
  limit = "50"
}

Invoke-RestMethod `
  -Method Post `
  -Uri "http://127.0.0.1:8080/api/search/similar/compare" `
  -ContentType "application/x-www-form-urlencoded" `
  -Body $body
```

## Console UI

```text
similar simhash-document-similarity 50 0.80
similar jaccard-token-similarity 50 0.50
similar-compare 50 0.80
```

## Интерпретация результатов

`score` всегда находится в диапазоне от `0.0` до `1.0`, но смысл score зависит
от алгоритма:

- для Jaccard это доля общих токенов в объединении токенов двух документов;
- для SimHash это близость 64-битных подписей.

Поэтому режим similarity search показывает не «абсолютную истину», а сравнение двух подходов к
поиску похожих документов.
