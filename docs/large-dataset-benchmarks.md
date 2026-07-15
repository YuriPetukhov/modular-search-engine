# Методика тестирования на 50 000 и 100 000 документов

Корпуса на 50 000 и 100 000 документов используются как контрольные размеры для выявления проблем с heap, GC, snapshot, восстановлением и конкурентным HTTP-доступом.

Объём 100 000 документов остаётся средним и не является production-scale нагрузкой. Промышленные выводы требуют измерений на миллионах документов или на реальном целевом корпусе.

## 1. Параметры воспроизводимости

Для каждого прогона фиксируются:

- модель CPU и число физических/логических ядер;
- объём RAM;
- ОС;
- JDK vendor и version;
- Maven и JMH version;
- JVM flags;
- состояние Turbo Boost / power plan;
- commit или tag проекта;
- dataset seed и параметры генерации.

Все сравниваемые варианты должны запускаться с одинаковым heap.

Рекомендуемый старт:

```powershell
java -Xms4g -Xmx4g -jar ...
```

Если появляются `OutOfMemoryError` или постоянный full GC, повторить с 8 GB и зафиксировать это как требование памяти, а не скрывать изменение.

## 2. Собрать benchmark JAR

```powershell
mvn -pl search-benchmark -am clean package -DskipTests
New-Item -ItemType Directory -Force .\benchmark-results | Out-Null
```

## 3. Boolean search: 50k и 100k

```powershell
java -Xms4g -Xmx4g `
  -jar .\search-benchmark\target\benchmarks.jar `
  ".*BooleanSearchJmhBenchmark.*" `
  -p documentCount=50000,100000 `
  -p queryCount=500 `
  -wi 5 `
  -i 10 `
  -f 3 `
  -t 1 `
  -prof gc `
  -rf json `
  -rff .\benchmark-results\boolean-50k-100k.json
```

Матрица включает:

- sorted;
- hash;
- Lucene;
- AND;
- OR;
- query-only count;
- full materialization.

Проверить не только `Score`, но и:

- `gc.alloc.rate.norm`;
- error interval;
- число совпадений;
- отсутствие расхождений между `countMatches` и `search().size()`.

## 4. Parallel indexing: 50k и 100k

```powershell
java -Xms4g -Xmx4g `
  -jar .\search-benchmark\target\benchmarks.jar `
  ".*ParallelIndexingJmhBenchmark.*" `
  -p documentCount=50000,100000 `
  -p parallelism=1,2,4,8 `
  -wi 5 `
  -i 10 `
  -f 3 `
  -t 1 `
  -prof gc `
  -rf json `
  -rff .\benchmark-results\parallel-indexing-50k-100k.json
```

Сравнить:

- cold executor;
- reused executor;
- speedup относительно одного worker;
- эффективность масштабирования;
- нормализованные аллокации;
- точку, после которой дополнительные потоки перестают помогать.

## 5. Top-k: 50k и 100k кандидатов

```powershell
java -Xms2g -Xmx2g `
  -jar .\search-benchmark\target\benchmarks.jar `
  ".*TopKJmhBenchmark.*" `
  -p candidateCount=50000,100000 `
  -p limit=10,100 `
  -wi 5 `
  -i 10 `
  -f 3 `
  -t 1 `
  -prof gc `
  -rf json `
  -rff .\benchmark-results\top-k-50k-100k.json
```

## 6. Сгенерировать реальные TSV

```powershell
.\scripts\generate-benchmark-dataset.ps1 `
  -DocumentCount 50000 `
  -OutputPath .\data\benchmark-50000.tsv

.\scripts\generate-benchmark-dataset.ps1 `
  -DocumentCount 100000 `
  -OutputPath .\data\benchmark-100000.tsv
```

Файлы генерируются детерминированно и используют ту же схему термов, что `ParallelIndexingJmhBenchmark`.

## 7. Application-level тест

Для каждого размера:

1. Удалить старый snapshot.
2. Запустить Console UI.
3. Выполнить `index-file` с 1, 2, 4 и 8 worker-ами.
4. Проверить AND, OR и BM25.
5. Сохранить snapshot.
6. Завершить процесс.
7. Запустить снова.
8. Проверить число документов и те же запросы.
9. Зафиксировать размер snapshot.
10. Зафиксировать peak heap и GC.

Пример:

```text
index-file 8 data/benchmark-100000.tsv
search and term0010 term0020 term0030
search or term0010 term0020 term0030
rank 10 term0010 term0020 term0030
save
exit
```

Для Web UI default upload limit равен 5 MB и для 100 000 документов недостаточен. Для локального теста увеличьте:

```properties
web.upload.max-bytes=104857600
```

Production API должен принимать потоковый import, а не загружать весь файл в память.

## 8. HTTP load test

После загрузки коллекции проверить:

- 1, 8, 16 и 32 concurrent clients;
- AND, OR и ranked mix;
- p50, p95 и p99;
- throughput;
- error rate;
- поведение во время batch indexing;
- отсутствие частично обновлённых результатов;
- стабильность после 30–60 минут нагрузки.

Для этого лучше использовать k6, Gatling или JMeter. JMH не предназначен для HTTP load testing.

## 9. Correctness oracle

Для фиксированного набора минимум из 500 запросов:

- сравнить document ID собственного sorted/hash индекса;
- сравнить count с Lucene;
- для BM25 отдельно проверять детерминированность и tie-breaking;
- сохранять seed и queries вместе с результатами.

Lucene ranking нельзя считать побитово идентичным custom BM25 без выравнивания analyzer и всех scoring parameters. Сравнивать следует согласованный контракт, а не только числа score.

## 10. Критерии успешного прогона

Результат считается подтверждённым, если:

- нет ошибок и `OutOfMemoryError`;
- все correctness checks проходят;
- snapshot восстанавливает все документы;
- повторные запуски дают сопоставимые результаты;
- error intervals достаточно узкие;
- reused executor не деградирует при высокой parallelism;
- p95/p99 HTTP latency записаны;
- peak heap оставляет запас;
- все JSON-результаты и параметры окружения сохранены в репозитории или release artifacts.

Не следует заранее задавать «хороший» p95 без требований продукта. Сначала измерить baseline, затем установить SLO.
