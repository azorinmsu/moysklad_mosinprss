# Руководство студента

## Цели

Научиться формулировать гипотезу, воспроизводить проблему памяти или паузы, измерять её и доказывать эффект изменения. Исправление кода без измерений не считается выполненным заданием.

## Оборудование

Желательно 4 CPU и 8 ГБ свободной памяти для коротких профилей. Полные профили на 30 минут и сравнение сборщиков требуют отдельного окна и не запускаются командой сборки. Запишите модель CPU, объём RAM и версию `java -version`.

## Установка

1. Поставьте JDK 21 HotSpot. `JAVA_HOME` должен указывать на него. Скрипты также ищут JDK 21 в SDKMAN.
2. Поставьте Docker и Docker Compose.
3. Поставьте Python 3 и выполните `python3 -m pip install -r analysis/requirements.txt`.
4. k6 нужен только для HTTP-профилей.
5. VisualVM, JDK Mission Control и Eclipse MAT ставятся отдельно и не входят в сборку.

## IntelliJ IDEA

Откройте корневой `pom.xml`. Уровень языка — 21. Запуск тестов из IDE использует те же теги JUnit. Не включайте группу `acceptance`, пока не готовы смотреть ожидаемые падения исходной реализации.

## Сборка и тесты

```bash
./mvnw test
./mvnw verify -Preproduction
./scripts/run-task.sh 07
```

Студенческие заготовки помечены `@Disabled` и тегом `student`. Снимите оба маркера, когда реализуете проверку.

## Приложение и Grafana

```bash
./mvnw -pl application -am package -DskipTests
docker compose up -d application prometheus grafana
```

Grafana: `http://localhost:3000`. Дашборды подхватываются из `monitoring/grafana`. Переменные `task_id`, `experiment_id`, `garbage_collector` соответствуют тегам Micrometer. `histogram_quantile` не является точным максимумом паузы.

## Инструменты

- VisualVM и JMC подключаются к локальному процессу.
- Heap dump: `./scripts/collect-heap-dump.sh <pid> results/heap.hprof`, затем Eclipse MAT: Dominator Tree, Shallow/Retained Heap, Path to GC Roots.
- JFR: `./scripts/collect-jfr.sh <pid> 30 results/recording.jfr`.
- NMT включается флагом `-XX:NativeMemoryTracking=detail`. Сводка: `./scripts/collect-native-memory.sh <pid>`.
- `jcmd <pid> VM.classloader_stats` и `jcmd <pid> Thread.print` показывают загрузчики и потоки.
- GC-лог: `-Xlog:gc*,gc+age=trace,gc+ref=debug,safepoint`.

`System.gc()` ничего не гарантирует. Отсутствие события GC не доказывает отсутствие утечки.

## Отчёт

Шаблон — `docs/REPORT_TEMPLATE.md`. Для каждого задания заполните гипотезу, конфигурацию, методику, измерения до и после, графики и ограничения. Пороги задания 10 в `application.yml` — целевые значения полного профиля, а не обязательный unit-тест на любом компьютере.

## Типичные ошибки

- Считать рост Heap Used между сборками утечкой.
- Складывать конкурентные фазы в STW.
- Сравнивать сборщики на разной нагрузке или одном прогоне.
- Ожидать, что SoftReference доживёт до OOM.
- Удалять из кеша новую запись, когда в очередь попала старая ссылка того же ключа.
- Оставлять ThreadLocal при исключении.
- Считать virtual thread потоком с собственным `-Xss`.
