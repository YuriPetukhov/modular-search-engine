# Raw benchmark artifacts

Контрольные JMH-прогоны от 15 июля 2026 года:

- `boolean-final.json` / `.log` — Boolean Search: sorted, hash и Lucene adapter;
- `top-k-final.json` / `.log` — full sort и bounded heap;
- `parallel-cold-100k.json` / `.log` — параллельная индексация с новым executor;
- `parallel-reused-100k.json` / `.log` — параллельная индексация с reused executor;
- `environment.txt` — снимок программного и аппаратного окружения.

Методика, команды, таблицы и ограничения интерпретации описаны в [`../docs/benchmark-results.md`](../docs/benchmark-results.md).
