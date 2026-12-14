# Отчёт по лабораторной работе

Для каждого задания заполните разделы. Код без измерений не принимается.

## Задание 1. Жизненный цикл объектов и типы ссылок

- **Описание проблемы и гипотеза:** В работе проверяем, как JVM удерживает и освобождает объекты при разных типах ссылок (`Strong`, `Soft`, `Weak`, `Phantom`) и как молодые объекты переживают сборки и переходят в старшее поколение. Гипотеза: `WeakReference` очищается без исчерпания памяти сразу после потери сильных ссылок; `SoftReference` переживает обычную нагрузку, но сбрасывается под давлением и зависит от `-Xms`/`-Xmx` и `SoftRefLRUPolicyMSPerMB`; `PhantomReference.get()` всегда даёт `null`, а `Reference.reachabilityFence` не даёт JIT раньше времени отпустить объект.
- **Оборудование и JVM:** AMD Ryzen 7 5700U (16 CPU), 30 GiB RAM, `Linux 7.3.8-1-cachyos x86_64`, OpenJDK `21.0.13.1+2` (HotSpot).
- **Методика и профиль:** Использован профиль `development` и `full` (для теста сравнения политик `SoftRefLRUPolicyMSPerMB`). Все эксперименты с GC запускались в изолированной дочерней JVM (`ExperimentMain` / `ForkedJvmRunner`) с логированием `-Xlog:gc*,gc+age=trace,gc+ref=debug`.
- **Результаты тестов:**
  - `StudentTask01Test` (1/1 PASS) и полный набор Задания 01 (`ALLOW_FULL=1 ./scripts/run-task.sh 01 --profile full`): **14/14 PASS** (`StrongReferenceTest`, `WeakReferenceExperimentTest`, `SoftReferenceExperimentTest`, `PhantomReferenceExperimentTest`, `ReferenceQueueTest`, `ReachabilityFenceTest`, `ObjectLifecycleExperimentTest`, `ObjectPromotionExperimentTest`).
- **Измерения (`ExperimentMain`):**

  | Эксперимент | Конфигурация JVM | Итог | Наблюдения |
  |---|---|---|---|
  | `weak-refs` | `-Xms32m -Xmx32m -XX:+UseSerialGC` | PASS | `heldWhileStrong=true`, после `data=null` собрался без OOM (`cleared=true`) |
  | `phantom-refs` | `-Xms32m -Xmx32m -XX:+UseSerialGC` | PASS | `getIsNull=true`, после сборки поставлен в `ReferenceQueue` (`enqueued=true`) |
  | `soft-refs low` | `-Xms128m -Xmx128m -XX:+UseSerialGC` | PASS | `created=8, cleared=0, survived=8` (при низкой нагрузке ссылки живы) |
  | `soft-refs high` | `-Xms128m -Xmx128m -XX:+UseSerialGC` | PASS | `created=4000, cleared=3903, survived=97` (210 строк Pause в `gc.log`) |
  | `soft-refs high` | `-Xms128m -Xmx128m -XX:+UseG1GC` | PASS | `created=4000, cleared=3875, survived=125` (509 строк Pause) |
  | `soft-refs high` | `-Xms256m -Xmx256m -XX:+UseG1GC` | PASS | `created=4000, cleared=3798, survived=202` (334 строки Pause) |
  | `soft-refs high` | `-Xms512m -Xmx512m -XX:+UseG1GC` | PASS | `created=4000, cleared=3566, survived=434` (166 строк Pause) |
  | `soft-refs high` | `-Xms1024m -Xmx1024m -XX:+UseG1GC` | PASS | `created=4000, cleared=3064, survived=936` (66 строк Pause) |
  | `soft-refs high` (policy) | G1 `128m`, `SoftRefLRUPolicyMSPerMB=0 / 1000 / 5000` | PASS | Выжило `32` (при `0`) и `125` (при `1000` и `5000`) из `4000` |
  | `promote` (Serial) | `-Xms64m -Xmx64m -Xmn16m -XX:+UseSerialGC` | PASS | `liveChunks=40`; порог возраста снизился с `2` до `1`, `Tenured` вырос `2074K -> 3483K` |
  | `promote` (G1) | `-Xms64m -Xmx64m -XX:+UseG1GC` | PASS | `liveChunks=40`; порог `15`, в survivor видны `age 1` и `age 3`, Heap `38M -> 2M(64M)` (`Tenured` отдельно не печатается -> `n/a`) |

- **Анализ GC logs и графики:**
  - По `gc+age=trace` видно пошаговое старение объектов в Survivor (на Serial из-за меньшего survivor `1600K` адаптивный tenuring threshold быстро упал до `1`, и долгоживущие чанки ушли в `Tenured`; на G1 с большим survivor объекты дожили до `age 3`).
  - По `gc+ref=debug` видно фазу `Preclean SoftReferences` на циклах G1: при росте `-Xmx` со `128m` до `1024m` число очищенных `SoftReference` падает с `3875` до `3064`, а число пауз — с `509` до `66`.
  - Сводка и графики собраны в `results/task-01/report.md` и `results/task-01/*/charts/metrics.png` командой `python3 analysis/plot_results.py --task 01 --results results`.
- **Изменения в коде:** В `experiments/src/test/java/dev/gclab/reference/StudentTask01Test.java` сняты `@Disabled` и `@Tag("student")`, проверены `WeakReference`/`SoftReference` при сильной ссылке, `PhantomReference.get() == null` и `Reference.reachabilityFence`.
- **Ограничения эксперимента:** На G1 в строке `Pause Young` размеры Young/Old раздельно не публикуются (`n/a`, не `0`). При давлении `soft-refs high` (4000 аллокаций по 512 КБ за секунды) на малом Heap `128m` политики `1000` и `5000` дают одинаковый результат, так как память заканчивается быстрее таймаута LRU.
- **Выводы и ответы на контрольные вопросы:**
  - *Почему `WeakReference` очищается при свободном Heap?* По контракту она не удерживает объект от сборки: как только нет сильных/мягких ссылок, GC очищает её на ближайшем цикле независимо от свободного места.
  - *Чем `ReferenceQueue` отличается от освобождения памяти?* Очередь лишь уведомляет код о том, что ссылка уже очищена (поставлена в очередь после обнаружения недостижимости), а сама память объекта в Heap освобождается в ходе фаз сборки/уплотнения.
  - *Почему `SoftReference` нельзя считать кешем до OOM?* Время жизни зависит от `SoftRefLRUPolicyMSPerMB` и доступной памяти; при всплеске аллокаций ссылки могут сброситься заранее или, наоборот, при большом их числе вызвать частые сборки.

---

## Задание 2. Измерение Stop-the-World пауз

- **Описание проблемы и гипотеза:** Внешний монитор задержек (`PauseMonitor`, период 10 мс по `System.nanoTime()`) фиксирует просрочки пробуждения потока, но сам по себе не отличает реальную STW-паузу GC от safepoint без GC, планировщика ОС или `sleep`. При этом конкурентные фазы GC (`Concurrent Mark`) в STW не входят, а перекрывающиеся записи GC и safepoint нужно объединять, а не складывать дважды.
- **Оборудование и JVM:** AMD Ryzen 7 5700U (16 CPU), 30 GiB RAM, `Linux 7.3.8-1-cachyos x86_64`, OpenJDK `21.0.13.1+2` (HotSpot).
- **Методика и профиль:** Профиль `development`: unit- и fixture-тесты парсеров и классификатора, плюс дочерний JVM-эксперимент `pause-pressure` (2-секундный поток аллокаций по 128 КБ с `PauseMonitor` и `-Xlog:gc*,gc+age=trace,gc+ref=debug,safepoint`). Для анализа логов использован `analysis/gc_log_parser.py` (объединение интервалов `union_ns`).
- **Результаты тестов:**
  - `StudentTask02Test`: **2/2 PASS** (`PauseHistogram` перцентили на известных сэмплах, объединение перекрытия GC+safepoint и исключение конкурентных фаз в `StwCalculator`, разделение причин в `PauseClassifier`).
  - `./scripts/run-task.sh 02`: **9/9 PASS** (`GcLogParserTest`, `SafepointLogParserTest`, `NonGcPauseExperimentTest`, `PauseHistogramTest`, `PauseMonitorTest`, `RequestLatencyCorrelationTest`, `StopTheWorldExperimentTest`), а также `StwCalculatorTest` (2/2 PASS) и Python-тесты `analysis/tests/test_gc_log_parser.py` (3/3 PASS).
- **Измерения (`pause-pressure` в `results/task-02/`):**

  | Конфигурация | Аллоцировано (2 с) | Пауз в логе / `gcCount` | Средняя пауза, мс | P50 / P95 / P99, мс | Макс. GC / Safepoint, мс | Суммарный STW (union), мс | STW ratio |
  |---|---|---|---|---|---|---|---|
  | Serial `128m` | 2.72 ТБ (`2718046355456` Б) | 407 / 406 | 0.280 | 0.245 / 0.463 / 0.890 | 2.209 / 2.240 | 131.375 (окно 2201 мс) | 5.969% |
  | G1 `128m` | 2.39 ТБ (`2387253002240` Б) | 210 / 209 | 0.810 | 0.770 / 1.279 / 1.618 | 1.965 / 2.023 | 184.413 (окно 2201 мс) | 8.379% |
  | G1 `512m` | 3.28 ТБ (`3276189597696` Б) | 53 / 53 | 1.074 | 1.003 / 1.566 / 2.025 | 2.203 / 2.242 | 61.295 (окно 1477 мс) | 4.150% |

  - Во всех трёх прогонах `PauseMonitor` показал `pauseSamples=0`, так как каждая отдельная пауза GC была короче порога монитора (`10 мс + 2 мс`), а вот GC- и safepoint-логи зафиксировали все события точно.
  - На G1 увеличение Heap со `128m` до `512m` уменьшило частоту пауз с `209` до `53` за прогон и снизило долю STW с `8.38%` до `4.15%`.
- **Анализ GC logs и графики:**
  - В логах каждому событию `Pause Young` соответствует перекрывающийся `Safepoint "G1CollectForAllocation"` (или `GenCollectForAllocation` у Serial) на ~2 мс; при суммировании без `union` время STW завысилось бы примерно вдвое.
  - Сводка и графики сохранены в `results/task-02/report.md` и `results/task-02/*/charts/metrics.png`.
- **Изменения в коде:** Реализован `experiments/src/test/java/dev/gclab/monitor/StudentTask02Test.java` (сняты `@Disabled` и `@Tag("student")`, проверены перцентили P50/P95/P99/P99.9 и расчёт STW/классификация причин); для работы парсеров восстановлен тестовый лог `experiments/src/test/resources/gc-logs/mixed-g1.log`.
- **Ограничения эксперимента:** В этом прогоне оценивалась изолированная нагрузка `pause-pressure` без HTTP/k6, поэтому задержка HTTP-запросов равна `n/a`. При коротких паузах (< 2.3 мс) `PauseMonitor` с периодом 10 мс их не замечает — нужен GC-лог или JFR.
- **Выводы и ответы на контрольные вопросы:**
  - *Почему максимум паузы нельзя брать только из `histogram_quantile`?* `histogram_quantile` оценивает квантиль интерполяцией по фиксированным корзинам (buckets) и теряет точность в хвосте, особенно в последнем широком бакете; точный максимум есть только в GC-логе или JFR.
  - *Что такое time to safepoint (TTSP)?* Время от запроса safepoint со стороны JVM до момента, когда все прикладные потоки дойдут до безопасных точек и остановятся.
  - *Почему `concurrent mark` не входит в STW?* В конкурентной фазе потоки приложения продолжают исполняться параллельно со сборщиком; останавливаются они только на коротких STW-фазах (initial mark, remark и т.п.).

---

## Задание 3. Сравнение сборщиков мусора

- **Описание проблемы и гипотеза:** Нужно сравнить `Serial`, `Parallel`, `G1`, негенерационный `ZGC` (`-XX:+UseZGC -XX:-ZGenerational`), `Generational ZGC` (`-XX:+UseZGC -XX:+ZGenerational`) и `Shenandoah` на одной нагрузке. Гипотеза: у ZGC и Shenandoah минимальные STW-паузы за счёт конкурентной работы и барьеров, а Serial/Parallel держат высокий throughput на коротких циклах, но дают более длинные STW при росте живого Heap.
- **Оборудование и JVM:** AMD Ryzen 7 5700U (16 CPU), 30 GiB RAM, `Linux 7.3.8-1-cachyos x86_64`, OpenJDK `21.0.13.1+2`.
- **Методика и профиль:** Профиль `development`: проверка `CollectorCatalog` и MXBean (`gc-probe`) через `run-experiment.sh --task 03` при `-Xms1024m -Xmx1024m` + одинаковая 2-секундная аллокационная нагрузка `pause-pressure` на всех 6 сборщиках с `-Xlog:gc*,safepoint`.
- **Результаты тестов:**
  - `StudentTask03Test`: **1/1 PASS**.
  - `./scripts/run-task.sh 03`: **12/12 PASS** (`GarbageCollectorAvailabilityTest`, `GarbageCollectorConfigurationTest`, `ExperimentConfigurationConsistencyTest`, `GcMetricsExtractionTest`, `ExperimentResultAggregationTest`).
- **Измерения (`pause-pressure`, `-Xms1024m -Xmx1024m`):**

  | Сборщик | Флаги | Аллоцировано (2 с), ГБ | `gcCount` / пауз в логе | P99 паузы, мс | Макс. пауза, мс | Суммарный STW (union), мс | STW ratio |
  |---|---|---|---|---|---|---|---|
  | Serial | `-XX:+UseSerialGC` | 2780.75 | 51 / 51 | 1.284 | 1.403 | 23.595 | 1.501% |
  | Parallel | `-XX:+UseParallelGC` | 2365.68 | 42 / 42 | 2.139 | 2.204 | 31.476 | 1.935% |
  | G1 | `-XX:+UseG1GC` | 2626.54 | 27 / 27 | 3.192 | 3.385 | 37.845 | 2.400% |
  | ZGC | `-XX:+UseZGC -XX:-ZGenerational` | 1417.23 | 80 / 66 | 0.021 | 0.025 | 2.241 | 0.090% |
  | Generational ZGC | `-XX:+UseZGC -XX:+ZGenerational` | 2522.97 | 92 / 71 | 0.032 | 0.040 | 2.582 | 0.139% |
  | Shenandoah | `-XX:+UseShenandoahGC` | 2242.33 | 96 / 72 | 0.279 | 0.396 | 7.245 | 0.440% |

- **Графики и артефакты:** Сводка `results/task-03/report.md` и графики `results/task-03/*/charts/metrics.png`.
- **Ограничения эксперимента:** Выполнен короткий `development`-прогон без 5-минутной HTTP-матрицы (`ALLOW_FULL=1`). На `pause-pressure` почти все объекты умирают мгновенно без большого live set в Old, поэтому преимущества ZGC/Shenandoah видны по субмиллисекундным паузам (`0.025–0.396 мс`), но пропускная способность на коротком окне у негенерационного ZGC ниже из-за отсутствия молодого поколения (`1417.23 ГБ` против `2522.97 ГБ` у Generational ZGC).
- **Выводы и ответы на контрольные вопросы:**
  - *Чем Generational ZGC отличается от ZGC на этой JDK?* Без `-XX:+ZGenerational` ZGC на этой JDK негенерационный (`ZGC Pauses`/`ZGC Cycles`) и сканирует весь Heap; Generational ZGC делит объекты на young/old (`ZGC Minor/Major`), резко повышая throughput на потоке короткоживущих объектов (`2523` против `1417` ГБ за 2 с).
  - *Почему RSS нельзя подменять Heap used?* RSS процесса включает помимо Java Heap ещё Metaspace, стеки потоков, Code Cache, direct buffers и структуры самого GC (например, таблицы страниц/маркировки).
  - *Когда Serial уместнее G1?* В маленьких контейнерах/утилитах с 1–2 CPU и небольшим Heap (десятки–сотни МБ), где накладные расходы параллельных потоков и remembered sets у G1 не окупаются.

---

## Задание 4. Оптимизация размера Heap

- **Описание проблемы и гипотеза:** `NaiveReportService` при генерации отчёта удерживает в памяти все товары, копии payload и по 12 дубликатов строк на заказ, из-за чего live set линейно растёт до `OutOfMemoryError` на малом Heap. Гипотеза: потоковый расчёт тех же агрегатов в `OptimizedReportGenerator` резко снизит аллокации и позволит обработать десятки тысяч заказов даже при `-Xmx32m`/`-Xmx64m`.
- **Оборудование и JVM:** AMD Ryzen 7 5700U, 30 GiB RAM, `Linux 7.3.8-1-cachyos x86_64`, OpenJDK `21.0.13.1+2`.
- **Результаты тестов:**
  - `StudentTask04Test`: **1/1 PASS**.
  - `./scripts/run-task.sh 04`: **8/8 PASS**.
  - `HeapOptimizationAcceptanceTest` (`-Pacceptance`): **3/3 PASS** (идентичный `ReportSummary`, снижение аллокаций > 30%, 5000 заказов в `-Xms64m -Xmx64m` без OOM).
- **Измерения до и после оптимизации:**
  - `AllocationMeter` (80 заказов, payload 64 Б): `NaiveReportService = 109 328 Б`, `OptimizedReportGenerator = 56 160 Б` (**51.37%** от наивной версии, при этом ничего не удерживается между итерациями).
  - Стресс-прогон в `-Xms32m -Xmx32m -XX:+UseSerialGC` на **80 000 заказах**: `heap-oom` (`NaiveReportService`) падает с **`OutOfMemoryError` (`oom=true`)**, тогда как `report-optimized` (`OptimizedReportGenerator`) завершается без ошибок (`oom=false, orders=80000, checksum=3236231, total=60245454.22`).
  - Влияние `G1HeapRegionSize` на `humongous` (`byte[900_000]` при `-Xms128m -Xmx128m`): при `1m` в `gc.log` фиксируются `Humongous regions: 1->1`, а при `4m` — `Humongous regions: 0->0` (900 КБ меньше половины 4 МБ региона).
  - Серия `run-experiment.sh --task 04` (`heap-probe` на G1 `128m`–`1024m`) сохранена в `results/task-04/report.md`.
- **Изменения в коде:** В `experiments/src/main/java/dev/gclab/report/OptimizedReportGenerator.java` реализован потоковый проход без списков `products`, `payloadCopies`, `lines`, `upper`, `duplicates`, `totals`; добавлен `StudentTask04Test`.
- **Ограничения:** `ProductFactory.create(i)` по-прежнему создаёт временный `Product` на каждом шаге (поэтому аллокации снизились до ~51%, а не до нуля), но live set стал `O(distinctSkus)` вместо `O(orderCount * payload)`.
- **Выводы и ответы на контрольные вопросы:**
  - *Чем Xms отличается от Xmx?* `-Xms` задаёт начальный/минимальный размер committed Heap, а `-Xmx` — максимальный предел роста.
  - *Когда объект становится humongous?* В G1 любой объект размером больше половины размера региона (`G1HeapRegionSize / 2`) выделяется напрямую в humongous-регионы.
  - *Почему live set после GC важнее текущего Heap used?* Текущий `Heap used` растёт просто от нормальных короткоживущих аллокаций; реальное давление на память и риск OOM показывает именно объём выживших данных после полной/смешанной сборки (live set).

---

## Задание 5. Оптимизация аллокаций

- **Описание проблемы и гипотеза:** `InefficientOrderProcessor` создаёт лишние промежуточные объекты (конкатенация `String` в цикле `+`, три `List<Integer>` с боксингом и стримом, пересоздание `BigDecimal` из строк на каждой итерации), а `WholeFileProcessor` загружает файл целиком через `Files.readAllBytes`. Гипотеза: замена на `StringBuilder`, переиспользование неизменяемого списка индексов, свёрнутая арифметика `BigDecimal` и потоковое чтение буфером `8192` байт сократят аллокации кратно при полном совпадении результата.
- **Оборудование и JVM:** AMD Ryzen 7 5700U, 30 GiB RAM, `Linux 7.3.8-1-cachyos x86_64`, OpenJDK `21.0.13.1+2`.
- **Результаты тестов:**
  - `StudentTask05Test`: **1/1 PASS**.
  - `./scripts/run-task.sh 05`: **7/7 PASS**.
  - `AllocationOptimizationAcceptanceTest` (`-Pacceptance`): **4/4 PASS** (точное совпадение `label`, `orderId`, `indexes`, `price`, прохождение порога `<= 0.70`, буфер `<= 8192` Б).
- **Измерения до и после:**
  - `AllocationMeter` (150 вызовов после прогрева):
    - `InefficientOrderProcessor`: `2 611 304 Б` (**17 408.7 Б/op**)
    - `OptimizedOrderProcessor`: `135 600 Б` (**904.0 Б/op**) — **5.19% от исходного** (снижение аллокаций на **94.81%** при пороге задания `<= 70%`).
  - По файловой обработке (512 КБ файл): `WholeFileProcessor` держит буфер `524 288 Б`, `StreamingFileProcessor` — **`8 192 Б`** (контрольная сумма совпадает).
  - **JMH (`-prof gc`, `results/task-05/jmh-20261213T131652/benchmark-result.json`):**
    - `OrderMappingBenchmark.inefficientMapping`: `0.311 ops/us` (`3.385 us/op` avgt), `16 075–16 460 B/op`.
    - `StringConcatenationBenchmark`: `concatenation = 7 885.38 B/op` vs `builder = 1 704.01 B/op` (в ~4.6 раза меньше мусора).
    - `BoxingBenchmark`: `boxed = 2 072.01 B/op` (`0.691 us/op`) vs `primitive = ~0 B/op` (`0.023 us/op`, ~30x быстрее).
    - `CollectionAllocationBenchmark`: `copyThroughIntermediates = 1 488.00 B/op` (`2.92M ops/s`) vs `singleList = 272.00 B/op` (`37.33M ops/s`).
    - `BigDecimalBenchmark`: `fromStrings = 3 471.03 B/op` (`852K ops/s`) vs `fromValueOf = 880.00 B/op` (`8.95M ops/s`).
    - `StreamPipelineBenchmark`: `streamSum = 224.00 B/op` (`10.38M ops/s`) vs `loopSum = ~0 B/op` (`18.31M ops/s`).
    - `FileProcessingBenchmark.wholeFile` (64 КБ): `4 856.55 ops/s`, `66 023.34 B/op`.
- **Изменения в коде:** Реализованы `OptimizedOrderProcessor` (`StringBuilder`, общий `INDEXES`, прямой расчёт `price`), `StreamingFileProcessor` (`InputStream` с буфером `8192` Б) и `StudentTask05Test`.
- **Ограничения:** JMH запускался в smoke-конфигурации (`-f 1 -wi 1 -i 1`). Примечание по инфраструктуре: в `scripts/run-benchmarks.sh` опция `-Djmh.ignoreLock=true` указана после `-jar`, поэтому JMH запускался напрямую с `-D` до `-jar`.
- **Выводы и ответы на контрольные вопросы:**
  - *Почему JIT может удалить аллокацию в плохом бенчмарке?* Если результат вычисления никуда не передаётся (`Blackhole` или возврат из `@Benchmark`), dead code elimination и escape analysis выбрасывают саму работу и аллокацию.
  - *Где boxing создаёт объекты?* При помещении примитивов (`int`, `long`, `double`) в коллекции (`List<Integer>`), дженерики или при обходе `Stream<Integer>` вместо специализированных примитивных циклов/стримов.
  - *Почему порог 30% нельзя переносить на любую операцию?* Потенциал экономии зависит от структуры метода: где-то убраны десятки мегабайт промежуточных копий, а где-то основную долю занимает неизбежный выходной объект (DTO/буфер ввода-вывода).

---

## Задание 6. Stack и escape analysis

- **Описание проблемы и гипотеза:** `RecursiveCategoryTraversal` на глубоком дереве исчерпывает стек потока (`StackOverflowError`), тогда как итеративный обход через `ArrayDeque` переносит состояние из Stack в Heap и проходит любую глубину. Дополнительно исследуется влияние `-Xss`, `EscapeAnalysis` (`+DoEscapeAnalysis` vs `-DoEscapeAnalysis`) и разница в памяти между platform и virtual threads.
- **Оборудование и JVM:** AMD Ryzen 7 5700U, 30 GiB RAM, `Linux 7.3.8-1-cachyos x86_64`, OpenJDK `21.0.13.1+2`.
- **Результаты тестов:**
  - `StudentTask06Test`: **1/1 PASS** (цепочка глубиной 1000 и сверка с рекурсией на 200).
  - `./scripts/run-task.sh 06`: **8 тестов, 0 ошибок** (1 `assumeTrue` `INCONCLUSIVE` в `EscapeAnalysisExperimentTest` допустим по инструкции).
  - `IterativeTraversalAcceptanceTest` (`-Pacceptance`): **2/2 PASS** (глубина `100 000` без `StackOverflowError` + совпадение результата с рекурсией).
- **Измерения:**
  - Зависимость максимальной глубины рекурсии от `-Xss` (`ExperimentMain stack-depth`, потолок пробы `30 000`): `-Xss256k -> 1000`, `-Xss512k -> 4000`, `-Xss1m -> 19000`, `-Xss2m -> 30000`.
  - Память 200 потоков (`-Xss1m`, `ExperimentMain threads`): `platform` (`rssBefore=49896 КБ -> rssAfter=69124 КБ`, прирост **+19 228 КБ**), `virtual` (`49892 КБ -> 58592 КБ`, прирост **+8 700 КБ** — у виртуальных потоков нет отдельного фиксированного нативного стека размера `-Xss`).
  - **JMH (`results/task-06/jmh-20261213T133815/benchmark-result.json`):**
    - `EscapeAnalysisBenchmark.escaping` (`-XX:-DoEscapeAnalysis`): `6.14M ops/s`, `1536.00 B/op`.
    - `EscapeAnalysisBenchmark.nonEscaping` (`-XX:+DoEscapeAnalysis`): `87.71M ops/s`, `~0 B/op` (scalar replacement полностью убрал аллокации).
    - `ScalarReplacementBenchmark.scalarCandidate`: `185.59M ops/s`, `0.001 B/op`.
    - `RecursiveTraversalBenchmark.recursiveChain` (`16016 B/op`) vs `IterativeTraversalBenchmark.recursive` (`6400 B/op`).
- **Изменения в коде:** Реализованы `IterativeCategoryTraversal` (на `ArrayDeque`) и `StudentTask06Test`.
- **Ограничения и выводы:** Escape analysis — оптимизация JIT, а не гарантия размещения на стеке; перенос обхода на `ArrayDeque` снимает лимит `-Xss`, переводя память под стек обхода в управляемый Heap.
- **Ответы на контрольные вопросы:**
  - *Почему генератор дерева не должен быть рекурсивным?* Иначе он упадёт с `StackOverflowError` ещё при построении дерева, до запуска самого эксперимента обхода.
  - *Что такое scalar replacement?* Оптимизация JIT, при которой поля не-эскейпящего объекта раскладываются в локальные регистры/переменные без выделения объекта в Heap.
  - *Почему RSS virtual threads нельзя считать как N умножить на Xss?* Виртуальные потоки не резервируют отдельный native-стек `-Xss` каждый: их continuation хранятся в Heap и монтируются на небольшой пул carrier platform threads.

---

## Задание 7. Утечки памяти и кеширование

- **Описание проблемы и гипотеза:** `UnboundedProductCache` растёт бесконечно; `SoftReferenceProductCache` и `WeakReferenceProductCache` требуют аккуратной очистки `ReferenceQueue` (чтобы старая ссылка в очереди не удалила новую запись того же ключа) и защиты от cache stampede (single-flight); `ProductMetadata` содержал сильную обратную ссылку на ключ `Product`, мешающую сборке в `WeakHashMap`.
- **Оборудование и JVM:** AMD Ryzen 7 5700U, 30 GiB RAM, `Linux 7.3.8-1-cachyos x86_64`, OpenJDK `21.0.13.1+2`.
- **Результаты тестов:**
  - `StudentTask07Test`: **1/1 PASS**.
  - `./scripts/run-task.sh 07`: **15/15 PASS**.
  - Acceptance (`SoftReferenceCacheTest`, `WeakReferenceCacheTest`, `ReferenceQueueCleanupTest`, `ReferenceQueueConcurrencyTest`, `CacheStampedeTest`, `CacheMemoryLeakAcceptanceTest`): **12/12 PASS**.
- **Измерения:**
  - На тесте конкурентного промаха (6–8 потоков одновременно на один ключ) single-flight удерживает `repository.loadCount() == 1`.
  - Сравнение моделей кешей на 200 обращениях (горячее ядро + хвост до 50 ключей): `Bounded(20)` и `Caffeine(20)` стабилизировали размер на `20` при `hitRatio = 0.75` (`50` загрузок), тогда как `Unbounded`, `TTL(5s)`, `Soft` и `Weak` без давления памяти держали `50` записей.
  - `ProductMetadata.retainsKey(product)` после удаления поля `product` возвращает `false`, сохраняя `label()`.
- **Изменения в коде:** Общая логика кешей вынесена в `ReferenceCacheCore` (`SoftReferenceProductCache`, `WeakReferenceProductCache`: `ReferenceQueue` с identity-проверкой `entries.remove(key, ref)` и per-key `CompletableFuture` для single-flight); из `ProductMetadata` убрана сильная ссылка на `Product`; реализован `StudentTask07Test`.
- **Ограничения и выводы:** Использован профиль `development` (без 30-минутного k6-профиля 500 RPS). Даже с `SoftReference`/`WeakReference` без `drainReferenceQueue()` карта продолжает копить пустые записи `Keyed*Reference`.
- **Ответы на контрольные вопросы:**
  - *Почему `SoftReference` сама по себе не лечит утечку?* При обнулении значения GC в карте остаётся ключ + сам объект `SoftReference`, а при достаточном Heap мягкие ссылки вообще долго не очищаются.
  - *Чем слабый ключ отличается от слабого значения?* Слабый ключ (`WeakHashMap`) позволяет удалить запись, когда ключ больше не нужен снаружи (если значение на него не ссылается); слабое значение (`WeakReference` в `ConcurrentHashMap`) позволяет собрать тяжёлый объект значения, пока ключ в карте остаётся.
  - *Как возникает cache stampede?* Когда запись отсутствует/просрочена/очищена, и множество потоков одновременно промахиваются и идут в источник за одним и тем же ключом.

---

## Задание 8. Утечки через `ThreadLocal`

- **Описание проблемы и гипотеза:** `OrderContextService` клал в `ThreadLocal` объект с `byte[]` и не вызывал `CONTEXT.remove()`, из-за чего поток пула удерживал последний контекст и протекал им в следующий запрос (в т.ч. после исключений `fail-*`).
- **Оборудование и JVM:** AMD Ryzen 7 5700U, 30 GiB RAM, `Linux 7.3.8-1-cachyos x86_64`, OpenJDK `21.0.13.1+2`.
- **Результаты тестов:**
  - `StudentTask08Test`: **1/1 PASS**.
  - Acceptance (`ThreadLocalCleanupAcceptanceTest`, `ThreadLocalContextIsolationTest`, `ThreadLocalExceptionHandlingTest`): **6/6 PASS**.
  - `ThreadLocalStaleEntryExperimentTest` (`run-task.sh 08`): **PASS**; `ThreadLocalRetentionReproductionTest` после исправления ожидаемо падает (**FAIL после исправления** согласно `TEST_MATRIX.md`), подтверждая устранение исходного дефекта.
- **Измерения:**
  - В эксперименте `threadlocal-stale` (`--add-opens java.base/java.lang=ALL-UNNAMED`, `results/task-08/report.md`): динамические `ThreadLocal` без очистки оставили `80` записей в `ThreadLocalMap` (`before=0 -> after=80`).
  - После исправления `OrderContextService.current()` возвращает `null` и после успешного `handle`, и после `IllegalStateException`; следующий запрос на том же потоке видит `leaked == null`.
- **Изменения в коде:** В `OrderContextService.handle` добавлен блок `try { ... } finally { CONTEXT.remove(); }`; реализован `StudentTask08Test`.
- **Ограничения и выводы:** Один переиспользуемый `ThreadLocal` в пуле из `N` потоков не даёт бесконечного роста (держит по 1 значению на поток), но ломает изоляцию запросов и удерживает последний буфер, пока поток жив.
- **Ответы на контрольные вопросы:**
  - *Почему фиксированный пул может не расти бесконечно?* Потому что в `ThreadLocalMap` каждого потока лежит одно значение по одному `ThreadLocal`-ключу — максимум `N` записей (но они не освобождаются и протекают между запросами).
  - *Какая цепочка ссылок видна в Heap dump?* `Thread -> ThreadLocalMap -> Entry[] -> Entry -> value`.
  - *Почему `remove` нужен в `finally`?* Иначе при любом исключении в обработчике контекст останется висеть на рабочем потоке пула.

---

## Задание 9. Native memory, direct memory и Metaspace

- **Описание проблемы и гипотеза:** При стабильном Java Heap RSS процесса растёт из-за direct buffers, утечки `ClassLoader` (Metaspace) или большого числа стеков platform threads. Детерминированное освобождение direct memory в `close()`, снятие ссылок на загрузчики классов и ограничение пула потоков возвращают ресурсы в бюджет.
- **Оборудование и JVM:** AMD Ryzen 7 5700U, 30 GiB RAM, `Linux 7.3.8-1-cachyos x86_64`, OpenJDK `21.0.13.1+2`.
- **Результаты тестов:**
  - `StudentTask09Test`: **1/1 PASS**.
  - `./scripts/run-task.sh 09`: **9/9 PASS**.
  - Acceptance (`DirectBufferCleanupAcceptanceTest`, `ClassLoaderCleanupAcceptanceTest`, `ThreadPoolOptimizationAcceptanceTest`): **4/4 PASS**.
- **Измерения (`ExperimentMain`):**
  - `direct-oom` (`-XX:MaxDirectMemorySize=16m`): при удержании 16 буферов по 1 МБ 17-й падает с `OutOfMemoryError: Cannot reserve 1048576 bytes of direct buffer memory` (`oom=true, retained=16`). После реализации `ManagedDirectMemory` вызов `close()` (`Unsafe.invokeCleaner`) немедленно сбрасывает `retainedBytes` и `MemoryBeans.directUsed()` к исходному уровню.
  - `metaspace` (`-XX:MaxMetaspaceSize=32m`): загружено `3000` классов (`oom=false`); в `unload` (без удержания ссылок, как после `ClassLoaderLeakSimulator.releaseAll()`) выгружено `200` классов (`unloaded=200`).
  - `nmt` (`-XX:NativeMemoryTracking=summary`, `results/task-09/report.md`): `baselineTaken=true, diffPresent=true`.
- **Изменения в коде:** Реализованы `ManagedDirectMemory` (очистка через `Unsafe.invokeCleaner` в `close()`), `ClassLoaderLeakSimulator.releaseAll()` (`loaders.clear()`), `ThreadLeakSimulator.createControlled(int)` (фиксированный пул демонов с остановкой в `close()`) и `StudentTask09Test`.
- **Ограничения и выводы:** `sun.misc.Unsafe` даёт предупреждение компилятора на JDK 21 (так как `Arena` в JDK 21 ещё preview); NMT не покрывает все нативные аллокации сторонних библиотек/malloc.
- **Ответы на контрольные вопросы:**
  - *Почему Heap used может быть стабилен при росте RSS?* Рост происходит в off-heap областях: direct buffers, Metaspace, стеки потоков, нативные буферы и фрагментация аллокатора ОС.
  - *Что NMT не показывает?* Выделения памяти вне трекинга JVM (сторонние JNI/native-библиотеки, фрагментация malloc/jemalloc, page cache).
  - *Почему reserved, committed и RSS нельзя складывать в одно число?* Это перекрывающиеся метрики разного уровня: reserved — зарезервированная виртуальная адресация, committed — подтверждённая ОС память, RSS — фактически отображённые в RAM страницы.

---

## Задание 10. Комплексная оптимизация

- **Описание проблемы и гипотеза:** В исходном `ProductionOrderPipeline` сочетались 4 проблемы: безлимитный `ConcurrentHashMap` кеш товаров, бесконечное накопление `retainedReports` (`byte[8KB]`), неочищаемый `ThreadLocal` `CONTEXT` (`byte[32KB]`) и создание нового `Thread` на каждый запрос. Ограничение кеша, буферов отчётов, пула потоков и очистка `ThreadLocal` в `finally` стабилизируют память и число потоков при сохранении расчёта `price * quantity`.
- **Оборудование и JVM:** AMD Ryzen 7 5700U, 30 GiB RAM, `Linux 7.3.8-1-cachyos x86_64`, OpenJDK `21.0.13.1+2`.
- **Результаты тестов:**
  - `StudentTask10Test`: **1/1 PASS**.
  - `ProductionBusinessLogicTest`: **2/2 PASS**.
  - Acceptance (`ProductionMemoryStabilityTest`, `ProductionResourceBudgetTest`): **4/4 PASS**.
  - Performance (`-Pperformance`: `ProductionGcAcceptanceTest`, `ProductionLatencyAcceptanceTest`, `ProductionThroughputAcceptanceTest`, `ProductionSoakTest`): **5/5 PASS**.
  - `ProductionWorkloadReproductionTest` после исправления ожидаемо падает (**FAIL после исправления** по `TEST_MATRIX.md`), подтверждая устранение исходных утечек.
- **Измерения:**
  - Внутрипроцессный прогон `ProductionOrderPipeline` (500 вызовов на 25 SKU): **`18 893.1 req/s`**, `cachedProducts=8`, `retainedReportBuffers=8`, `startedWorkers=2`, `currentContext=null`, ошибок `0`.
  - Прогон `ProductionSoakTest` (1 с): `errors=0`, бизнес-логика `price * quantity` сохранена.
  - `run-experiment.sh --task 10` (`results/task-10/report.md`): `allocatedBytes=3011511451648, gcCount=53, pauseSamples=0`.
- **Изменения в коде:** В `ProductionOrderPipeline` кеш заменён на ограниченный `Caffeine` (`maximumSize=8`), `retainedReports` ограничен кольцом на `8` элементов, работа воркера перенесена в фиксированный пул из 2 потоков с остановкой в `close()`, `CONTEXT.remove()` вынесен в `finally`; добавлен `StudentTask10Test`.
- **Ограничения и выводы:** Прогон выполнен в режиме `development` / in-process smoke без 30-минутного стенда k6 на 500 RPS (`4 CPU, 2 ГБ`), поэтому абсолютные пороги `P99 <= 100 мс` из `application.yml` не переносятся напрямую как unit-порог на произвольную машину.
- **Ответы на контрольные вопросы:**
  - *Какие метрики показывают утечку надёжнее, чем Heap used между сборками?* Рост live set после сборок GC, число живых/удерживаемых записей, retained heap и цепочка Path to GC Roots в heap dump.
  - *Почему один и тот же порог задержки нельзя требовать на любом ноутбуке?* На P99 влияют число ядер, троттлинг, фоновые процессы ОС и виртуальная среда, поэтому абсолютные мс привязывают к конкретному стенду.
  - *Как вы отделили паузу GC от задержки приложения?* Сопоставлением временных интервалов из `-Xlog:gc*,safepoint` (исключая конкурентные фазы и объединяя перекрытия) с общим временем ответа запроса.

- Описание проблемы.
- Гипотеза.
- Конфигурация JVM.
- Конфигурация оборудования: CPU, RAM, `java -version`, ОС.
- Методика эксперимента.
- Нагрузочный профиль: smoke, development или full. Укажите фактический RPS и dropped iterations.
- Результаты тестов воспроизведения.
- Измерения до оптимизации.
- Анализ GC logs.
- Анализ JFR, если запись есть.
- Анализ Heap dump, если он относится к заданию.
- Описание изменений.
- Результаты проверочных тестов.
- Измерения после оптимизации.
- Сравнительная таблица.
- Графики.
- Объяснение результатов.
- Ограничения эксперимента. Недоступную метрику запишите как n/a.
- Выводы.

Не используйте рост Heap Used между сборками как единственное доказательство утечки. Не включайте конкурентные фазы в STW и не суммируйте перекрывающиеся интервалы повторно.
