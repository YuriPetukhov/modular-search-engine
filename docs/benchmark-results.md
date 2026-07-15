# Benchmark results

## Назначение

Документ фиксирует контрольные JMH-прогоны после финальных изменений проекта. Результаты относятся к конкретным операциям, параметрам и окружению и не являются универсальной характеристикой Apache Lucene, JVM или аппаратной платформы.

Дата повторного прогона: **15 июля 2026 года**.

## Окружение

| Параметр | Значение |
|---|---|
| ОС | Debian GNU/Linux 13 (trixie), Linux x86_64 |
| Среда | виртуализированный общий контейнер; выделенный CPU quota не зафиксирован |
| Доступные CPU | 56 виртуальных логических CPU, модель скрыта гипервизором |
| Доступная память | 4.0 GiB, swap отсутствует |
| JVM | OpenJDK 64-Bit Server VM 21.0.10+7-Debian-1deb13u1 |
| Компиляция актуальных классов | `javac --release 17` |
| JMH | 1.37 |
| Heap benchmark JVM | `-Xms2g -Xmx2g` |
| JMH threads | 1; внутренний параметр `parallelism` управляет worker-потоками алгоритма |
| GC profiler | `-prof gc` |

Полный снимок окружения сохранён в [`benchmark-results/environment.txt`](../benchmark-results/environment.txt).

Проект рассчитан на JDK 17. В доступном окружении отсутствовали Maven и JDK 17, поэтому контрольный JMH-runner был восстановлен из ранее собранного shaded JAR, а изменённые классы повторно скомпилированы с `--release 17`. Канонической проверкой сборки остаётся `mvn clean verify` на JDK 17 в GitHub Actions или локальном окружении разработчика.

## Методика

Все наборы данных генерируются детерминированно внутри benchmark-классов.

- Boolean Search: seed `42`, словарь из 1 000 термов, 30 уникальных термов на документ, 3 терма на запрос.
- Top-k: seed `42`, оценки кандидатов генерируются через `Random.nextDouble()`.
- Параллельная индексация: 60 синтетических термов на документ, словарь из 2 000 термов.
- Перед измерением каждый benchmark проверяет функциональный контракт сравниваемых реализаций там, где это предусмотрено сценарием.

### Boolean Search

```text
Warmup:      1 iteration × 100 ms
Measurement: 2 iterations × 100 ms
Forks:       1
Documents:   2 000
Queries:     200
Engines:     sorted, hash, Lucene
Modes:       AND, OR
```

Команда:

```powershell
java -Xms2g -Xmx2g -jar .\search-benchmark\target\benchmarks.jar `
  ".*BooleanSearchJmhBenchmark.*" `
  -p documentCount=2000 `
  -p queryCount=200 `
  -wi 1 -i 2 -w 100ms -r 100ms -f 1 -t 1 `
  -prof gc -rf json -rff benchmark-results/boolean-final.json
```

Короткая длительность делает этот прогон **контрольным**, а не итоговым нагрузочным тестом. Он подтверждает работоспособность актуального benchmark-контракта после добавления подготовки Lucene reader перед поиском.

### Top-k

```text
Warmup:      2 iterations × 200 ms
Measurement: 3 iterations × 200 ms
Forks:       1
Candidates:  50 000, 100 000
Limit:       10, 100
Algorithms:  full-sort, bounded-heap
```

Команда:

```powershell
java -Xms2g -Xmx2g -jar .\search-benchmark\target\benchmarks.jar `
  ".*TopKJmhBenchmark.*" `
  -p candidateCount=50000,100000 `
  -p limit=10,100 `
  -wi 2 -i 3 -w 200ms -r 200ms -f 1 -t 1 `
  -prof gc -rf json -rff benchmark-results/top-k-final.json
```

### Параллельная индексация

Cold и reused варианты запускались отдельно, чтобы тяжёлый сценарий на 100 000 документов завершался стабильно в ограниченном окружении.

```text
Warmup:      1 iteration × 100 ms
Measurement: 2 iterations × 100 ms
Forks:       1
Documents:   100 000
Parallelism: 1, 2, 4, 8
Variants:    cold executor, reused executor
```

Команды:

```powershell
java -Xms2g -Xmx2g -jar .\search-benchmark\target\benchmarks.jar `
  ".*ParallelIndexingJmhBenchmark.buildWithColdExecutor" `
  -p documentCount=100000 -p parallelism=1,2,4,8 `
  -wi 1 -i 2 -w 100ms -r 100ms -f 1 -t 1 `
  -prof gc -rf json -rff benchmark-results/parallel-cold-100k.json

java -Xms2g -Xmx2g -jar .\search-benchmark\target\benchmarks.jar `
  ".*ParallelIndexingJmhBenchmark.buildWithReusedExecutor" `
  -p documentCount=100000 -p parallelism=1,2,4,8 `
  -wi 1 -i 2 -w 100ms -r 100ms -f 1 -t 1 `
  -prof gc -rf json -rff benchmark-results/parallel-reused-100k.json
```

## Boolean Search

Среднее время одной операции, `µs/op`:

| Контракт | Движок | AND | OR |
|---|---:|---:|---:|
| Только количество | Sorted postings | 74.031 | 153.357 |
| Только количество | Hash postings | **37.801** | **169.084** |
| Только количество | Lucene adapter | 445.330 | 350.431 |
| Полная материализация | Sorted postings | **59.746** | **159.054** |
| Полная материализация | Hash postings | 101.575 | 481.671 |
| Полная материализация | Lucene adapter | 359.954 | 2 267.001 |

Интерпретация:

1. Hash postings показал минимальное время для AND в контракте `countMatches`.
2. Sorted postings оказался наиболее стабильным при полной материализации и особенно выгодным для OR, поскольку результат уже упорядочен.
3. Полная материализация Lucene adapter включает получение stored external ID, построение списка и его сортировку. Поэтому таблица не доказывает, что собственный индекс в целом быстрее Lucene.
4. Сравнение относится к небольшому синтетическому корпусу и короткому контрольному прогону. Для публикации общих performance-выводов нужен длительный запуск на выделенном хосте и реальном корпусе.

## Top-k

Среднее время одной операции:

| Кандидаты | Limit | Full sort, µs/op | Bounded heap, µs/op | Ускорение heap |
|---:|---:|---:|---:|---:|
| 50 000 | 10 | 9 095.241 | 126.460 | **71.9×** |
| 50 000 | 100 | 9 135.745 | 168.641 | **54.2×** |
| 100 000 | 10 | 20 502.279 | 252.907 | **81.1×** |
| 100 000 | 100 | 20 634.065 | 308.131 | **67.0×** |

Нормализованные аллокации:

| Кандидаты | Limit | Full sort | Bounded heap |
|---:|---:|---:|---:|
| 50 000 | 10 | около 431 KiB/op | около 428 B/op |
| 50 000 | 100 | около 431 KiB/op | около 1.85 KiB/op |
| 100 000 | 10 | около 863 KiB/op | около 433 B/op |
| 100 000 | 100 | около 863 KiB/op | около 1.86 KiB/op |

Вывод: когда `k` значительно меньше числа кандидатов, bounded priority queue соответствует ожидаемой сложности `O(n log k)` и существенно выгоднее полной сортировки `O(n log n)` как по времени, так и по временным аллокациям.

## Параллельная индексация: 100 000 документов

| Worker-потоки | Cold, ms/op | Reused, ms/op | Reused к cold | Speedup reused к 1 потоку |
|---:|---:|---:|---:|---:|
| 1 | 1 137.565 | 1 127.201 | −0.9% | 1.00× |
| 2 | 624.300 | **534.743** | −14.3% | **2.11×** |
| 4 | 728.500 | 562.103 | −22.8% | 2.01× |
| 8 | 679.291 | 684.086 | +0.7% | 1.65× |

В данном окружении лучший результат reused-варианта получен при двух worker-потоках:

```text
100 000 / 0.534743 ≈ 187 000 документов/с
```

Нормализованный объём аллокаций составил приблизительно `720.4 MB/op`, то есть около `7.2 KB` временных аллокаций на документ. Cold и reused варианты выделяют почти одинаковый объём памяти; преимущество reused связано прежде всего с отсутствием повторного создания и остановки executor.

Интерпретация:

1. Переход с одного worker на два дал подтверждённое ускорение около `2.1×`.
2. Четыре и восемь worker-потоков в общем виртуализированном окружении не улучшили результат. Возможные причины — ограничение фактически доступных CPU, конкуренция потоков, GC и стоимость объединения сегментов.
3. Reused executor быстрее cold при 1, 2 и 4 worker-потоках; при 8 результат находится практически на одном уровне.
4. Число worker-потоков нельзя выбирать только по количеству видимых CPU. Оно должно настраиваться и проверяться на целевой машине.
5. Ранее зафиксированный вывод об ускорении `6.6×` на восьми потоках не воспроизвёлся после изменений и в текущем окружении, поэтому он исключён из итоговых выводов.

## Итоговые выводы

1. Ограниченная приоритетная очередь — наиболее однозначный результат: при малом `k` она в десятки раз быстрее полной сортировки и выделяет существенно меньше памяти.
2. Для Boolean Search нет универсального победителя. Результат зависит от AND/OR, структуры postings и необходимости возвращать полный отсортированный список.
3. Сравнение с Lucene корректно только в рамках конкретного адаптера и контракта. Оно не является сравнением полноценных поисковых систем.
4. Параллельная индексация ускоряется только до точки насыщения доступных ресурсов. В текущем окружении оптимум — два worker-потока.
5. Временные аллокации параллельной индексации растут почти линейно и составляют около `7.2 KB` на документ. Снижение аллокаций является отдельным направлением оптимизации.

## Ограничения и следующие измерения

Перед промышленными выводами необходимо выполнить:

- `mvn clean verify` и повторные JMH-прогоны на JDK 17;
- длительные измерения с несколькими fork на выделенном физическом или стабильно закреплённом виртуальном хосте;
- Boolean Search на 50 000 и 100 000 документов;
- German Wikipedia или другой реальный корпус на 50 000/100 000 документов;
- application-level import/save/restart/restore;
- HTTP load test с p50/p95/p99;
- peak retained heap после построения индекса;
- размер и время сохранения snapshot;
- время восстановления;
- оценку качества поиска на размеченных запросах.

## Исходные данные

- [`benchmark-results/boolean-final.json`](../benchmark-results/boolean-final.json)
- [`benchmark-results/boolean-final.log`](../benchmark-results/boolean-final.log)
- [`benchmark-results/top-k-final.json`](../benchmark-results/top-k-final.json)
- [`benchmark-results/top-k-final.log`](../benchmark-results/top-k-final.log)
- [`benchmark-results/parallel-cold-100k.json`](../benchmark-results/parallel-cold-100k.json)
- [`benchmark-results/parallel-cold-100k.log`](../benchmark-results/parallel-cold-100k.log)
- [`benchmark-results/parallel-reused-100k.json`](../benchmark-results/parallel-reused-100k.json)
- [`benchmark-results/parallel-reused-100k.log`](../benchmark-results/parallel-reused-100k.log)
