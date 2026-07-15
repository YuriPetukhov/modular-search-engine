# Corpus statistics: HyperLogLog и Count-Min Sketch

Corpus statistics добавляет в проект отдельный режим корпусной статистики. Это не меняет существующий Boolean/BM25-поиск, exact phrase search, Aho-Corasick, KWIC и similarity search. Новый режим отвечает на другой вопрос: **какова структура корпуса по токенам и частотам?**

## Задача

Для текущего набора документов система считает:

- количество документов;
- общее количество токенов;
- число уникальных термов;
- top-N самых частотных термов;
- примерное потребление памяти алгоритмом;
- время выполнения.

Это полезно для будущих больших корпусов, например PDF-журналов: можно быстро оценивать словарь, частотные термы и отличие маленького demo-корпуса от большого потока документов.

## Алгоритмы

### `exact-corpus-statistics`

Baseline-реализация. Документы токенизируются, после чего точные частоты хранятся в `HashMap<String, Long>`.

Сильные стороны:

- точное число уникальных термов;
- точные частоты;
- простой и понятный baseline для сравнения.

Ограничение:

- память растёт вместе с размером словаря.

### `sketch-corpus-statistics`

Приближённая реализация:

- **HyperLogLog** оценивает число уникальных термов;
- **Count-Min Sketch** оценивает частоты терминов;
- bounded heavy-hitter candidate set хранит ограниченный набор кандидатов для вывода top terms.

Сильные стороны:

- фиксированная основная память для sketch-структур;
- подходит как идея для потоковой обработки больших корпусов.

Ограничения:

- число уникальных термов является оценкой;
- частоты могут быть завышены из-за коллизий Count-Min Sketch;
- top terms строятся по ограниченному набору кандидатов, поэтому это демонстрационный approximate-подход, а не полноценный production heavy-hitter engine.

## HTTP API

### Single algorithm

```text
POST /api/statistics/corpus
```

Form fields:

```text
algorithmId = exact-corpus-statistics | sketch-corpus-statistics
topTerms = 20
```

PowerShell example:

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

### Compare algorithms

```text
POST /api/statistics/corpus/compare
```

PowerShell example:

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

## Console UI

```text
stats exact-corpus-statistics 20
stats sketch-corpus-statistics 20
stats-compare 20
```

## Web UI

В разделе **Поиск** добавлен блок **Статистика корпуса**. Он позволяет запустить точный baseline или approximate-вариант, а также сравнить оба алгоритма на одном наборе документов.

## Интерпретация режима

Точный вариант на основе `HashMap` служит baseline и возвращает точный словарь и точные частоты. Приближённый вариант использует HyperLogLog для оценки числа уникальных термов и Count-Min Sketch для оценки частот. Сравнение показывает компромисс между точностью результата и ограниченным потреблением памяти при анализе больших текстовых корпусов.

## Связь с дальнейшим развитием

Режим corpus statistics подготавливает следующие направления:

- анализ больших PDF-корпусов;
- терминологический анализ;
- сравнение точных и approximate-структур;
- мониторинг потокового индексирования;
- будущие фильтры и статистические подсказки в Web UI.
