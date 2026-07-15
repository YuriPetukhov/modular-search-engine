# GitHub Actions CI

Файл `.github/workflows/ci.yml` запускает полный Maven lifecycle:

```text
mvn --batch-mode --no-transfer-progress clean verify
```

Workflow срабатывает:

- после каждого `push`;
- для каждого `pull_request`;
- вручную через вкладку **Actions**.

## Что проверяется

Запускаются все unit-, characterization-, lifecycle-, concurrency- и integration-тесты Maven reactor.

Используется:

```text
Ubuntu runner
Temurin JDK 17
Maven dependency cache
UTF-8
30-minute timeout
```

После каждого запуска Surefire/Failsafe reports сохраняются как workflow artifact на 14 дней, включая неуспешные прогоны.

## Установка

Скопировать в корень репозитория:

```text
.github/workflows/ci.yml
```

Затем:

```powershell
git add .github/workflows/ci.yml
git commit -m "ci: add Maven verification workflow"
git push
```

После push открыть:

```text
GitHub repository → Actions → CI
```

## Защита ветки

После первого успешного запуска можно включить обязательную проверку статуса для основной ветки.

## Что не запускается в обычном CI

JMH и FineWiki 50k/100k не стоит выполнять после каждого push:

- они существенно дольше обычных тестов;
- результаты зависят от общей нагрузки GitHub-hosted runner;
- большие datasets не следует хранить в обычном Git repository.

Для них лучше создать отдельный manual workflow на self-hosted runner.
