# Задание 09. Native memory, direct memory и Metaspace

## 1. Название

Задание 09. Native memory и Metaspace (10 баллов).

## 2. Цель

Объяснить рост RSS при относительно стабильном Heap.

## 3. Теоретическая часть

Direct buffers, Metaspace и стеки platform threads — разные источники. Reserved, committed и RSS не равны друг другу. NMT покрывает не всю native memory. Класс можно выгрузить только после освобождения `ClassLoader`, и `System.gc()` этого не гарантирует. На этой JDK 21 `Arena` всё ещё preview.

## 4. Описание исходного поведения

`DirectBufferHolder` удерживает direct buffers. `ClassLoaderLeakSimulator` удерживает загрузчики. `ThreadLeakSimulator` создаёт platform threads и не ограничивает пул. `ManagedDirectMemory` в исходной версии не реализован.

## 5. Что необходимо исследовать

`MaxDirectMemorySize`, `MaxMetaspaceSize`, `-Xss`, число потоков и лимиты ОС. Исчерпание памяти и потоков — только в дочернем процессе.

## 6. Что необходимо реализовать

Освобождение direct memory в `close()`, снятие ссылок на `ClassLoader` и пул фиксированного размера с корректным `shutdown`.

## 7. Как воспроизвести проблему

```bash
./scripts/run-task.sh 09
./scripts/collect-native-memory.sh <pid>
```

Флаг: `-XX:NativeMemoryTracking=detail`.

## 8. Какие готовые тесты запустить

`DirectMemoryLeakReproductionTest`, `DirectMemoryExhaustionExperimentTest`, `DirectBufferCleanupAcceptanceTest`, `ClassLoaderLeakReproductionTest`, `MetaspaceGrowthExperimentTest`, `ClassUnloadingExperimentTest`, `ThreadLeakReproductionTest`, `ThreadPoolOptimizationAcceptanceTest`, `NativeMemoryTrackingTest`.

## 9. Какие тесты реализовать самостоятельно

`StudentTask09Test`.

## 10. Какие метрики собрать

Heap used, RSS, direct count и direct memory, Metaspace, loaded и unloaded classes, reserved и committed stack.

## 11. Какие графики построить

RSS на фоне Heap used и direct memory до и после `close()`.

## 12. Критерии приемки

Direct memory возвращается к бюджету. Ссылки на ClassLoader можно отпустить. Пул ограничен и останавливается. Если выгрузка классов не наблюдалась, статус INCONCLUSIVE, а не PASS.

## 13. Контрольные вопросы

1. Почему Heap used может быть стабилен при росте RSS?
2. Что NMT не показывает?
3. Почему reserved, committed и RSS нельзя складывать в одно число?

## 14. Требования к отчёту

Разделите три сценария: direct memory, Metaspace и стеки потоков.
