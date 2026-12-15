# Java GC Laboratory

Учебный проект Order Processing Service для лабораторной работы по сборщикам мусора, памяти JVM и профилированию. Десять заданий независимы. Исходная версия содержит намеренные дефекты. Эталонные исправления лежат только в `teacher/solutions` и не нужны для сборки.

## Требования

- Linux, проверено на Ubuntu 22.04.
- JDK 21 HotSpot. В этом репозитории используется Temurin `21.0.12+1.1`. Скрипты ищут JDK 21 в `JAVA_HOME` или в каталоге SDKMAN.
- Maven Wrapper, Docker Compose, Python 3, k6 для нагрузочных профилей.
- IntelliJ IDEA открывает корневой `pom.xml`.

На Temurin 21 доступны Serial, Parallel, G1, ZGC и Shenandoah. Generational ZGC включается явно: `-XX:+UseZGC -XX:+ZGenerational`. Без `+ZGenerational` ZGC негенерационный. Флаг по умолчанию на этой сборке — `-XX:-ZGenerational`. Локаль может писать в GC-лог десятичную запятую (`1,250ms`); парсеры принимают и точку, и запятую. `java.lang.foreign.Arena` на этой сборке всё ещё preview, поэтому эталонное освобождение direct buffer использует `Unsafe.invokeCleaner`.

## Порты

| Сервис | Порт |
|---|---|
| application | 8080 |
| Prometheus | 9090 |
| Grafana | 3000 |

Переопределение — в `.env` по образцу `.env.example`.

## Команды

```bash
./mvnw clean verify
./mvnw test
./mvnw verify -Preproduction
./mvnw verify -Pacceptance
./mvnw verify -Pjvm-experiments
./scripts/run-task.sh 07
./scripts/run-experiment.sh --task 07 --gc g1 --heap 512m --profile development
./scripts/run-task.sh 03 --profile full
docker compose up -d prometheus grafana
docker compose up -d application
./scripts/run-benchmarks.sh --task 05
./scripts/generate-report.sh --task 07
./scripts/verify-solutions.sh
```

Те же цели есть в `Makefile`: `make test`, `make verify`, `make reproduction`, `make acceptance`, `make jvm-experiments`, `make monitoring`, `make application`.

Профиль `full` и сравнение сборщиков на 5 минут не запускаются обычной сборкой. Для них нужен `ALLOW_FULL=1`.

`./mvnw test` не включает reproduction, acceptance, jvm-experiment, slow, performance и незавершённые студенческие тесты. Падение acceptance на исходной версии ожидаемо и не ломает сборку: модуль acceptance выключен, пока не указан `-Pacceptance`.

## Сборка образа

```bash
./mvnw -pl application -am package -DskipTests
docker compose up -d application
```

Образ копирует `application/target/application-1.0.0.jar`. Внутри контейнера есть `curl` для healthcheck.

## Результаты

Каждый эксперимент пишет каталог `results/task-XX/<experiment-id>/`. Heap dump и JFR в Git не коммитятся.
