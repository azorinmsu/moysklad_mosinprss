# Архитектура

Корень — Maven-реактор `dev.gclab:java-gc-laboratory:1.0.0`.

| Модуль | Назначение |
|---|---|
| `test-support` | `ForkedJvmRunner`, JSON результата, статусы PASS, FAIL, INCONCLUSIVE, UNSUPPORTED. Spring нет. |
| `experiments` | Домен, дефектные и эталонные точки расширения, парсеры GC, кеши, генераторы, `ExperimentMain`. |
| `application` | Spring Boot 3.5, Actuator, Micrometer. HTTP-кеш по умолчанию ограничен, чтобы контейнер не тёк сам по себе. Неограниченный кеш выбирается параметром. |
| `benchmarks` | JMH. Shade-jar `benchmarks.jar`. |
| `acceptance-tests` | Проверка решения. По умолчанию модуль пропускается (`acceptance.skip=true`). |

Низкоуровневые сценарии OOM, StackOverflow, Metaspace, direct memory и матрица сборщиков запускают `dev.gclab.launcher.ExperimentMain` отдельным процессом. Результат — одна строка `EXPERIMENT_JSON`.

Патчи заданий независимы. Задания 4–10 правят разные классы: отчёт, аллокации, обход дерева, кеши и `ProductMetadata`, `OrderContextService`, native helpers, `ProductionOrderPipeline`.

Мониторинг: Prometheus читает `/actuator/prometheus`. Grafana поднимает десять дашбордов из файлов. k6 бьёт в HTTP с `constant-arrival-rate`. Профили smoke, development, full и soak задаются `PROFILE`.
