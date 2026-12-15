# Профилирование

## GC logs

```text
-Xlog:gc*,gc+age=trace,gc+ref=debug,safepoint:file=gc.log:time,uptime,level,tags
```

Парсер `GcLogParser` и `analysis/gc_log_parser.py` принимают десятичную запятую. Конкурентные фазы не считаются паузами. Точный максимум паузы берите из лога или JFR. `histogram_quantile` в Grafana — оценка.

## JFR

Запись: `./scripts/collect-jfr.sh <pid> 30 results/recording.jfr` или `-XX:StartFlightRecording=filename=recording.jfr,dumponexit=true,settings=profile`. В JMC смотрите GC, allocation и safepoint.

## Heap dump и MAT

`./scripts/collect-heap-dump.sh <pid> results/heap.hprof`. В MAT откройте Dominator Tree и Path to GC Roots. Для задания 7 ищите `ConcurrentHashMap` кеша. Для задания 8 цепочку `Thread -> ThreadLocalMap -> Entry -> value`. Файлы `*.hprof` не коммитятся.

## NMT и direct memory

Запуск с `-XX:NativeMemoryTracking=detail`. `jcmd <pid> VM.native_memory baseline`, затем `summary.diff`. Дополнительно `BufferPoolMXBean` с именем `direct` и RSS из `/proc/self/status`. NMT не равен RSS.

## VisualVM

Подключение к локальному процессу показывает Heap, потоки и sampler. Sampler не заменяет измерение allocated bytes через JMH GC profiler.

## JMH

```bash
./scripts/run-benchmarks.sh --task 05
java -jar benchmarks/target/benchmarks.jar -prof gc
```

Нужны warmup, measurement и forks. Результат потребляйте через Blackhole, иначе JIT удалит вычисление.
