# Задание 04. Оптимизация размера Heap

## 1. Название

Задание 04. Оптимизация размера Heap (10 баллов).

## 2. Цель

Подобрать Heap и увидеть влияние Xms, Xmx, региона G1 и humongous-объектов.

## 3. Теоретическая часть

`MaxGCPauseMillis` — цель G1, не гарантия. Adaptive IHOP сдвигает порог смешанных сборок. Объект больше половины региона G1 становится humongous.

## 4. Описание исходного поведения

`NaiveReportService` загружает все данные отчёта и удерживает товары, копии payload и много промежуточных строк. Малый Heap исчерпывается только в дочерней JVM.

## 5. Что необходимо исследовать

Конфигурации `-Xms128m -Xmx128m`, `256m`, `128m/512m`, `512m`, `1g`, `2g`. Для G1 по одному параметру: `MaxGCPauseMillis` 50/100/200, `InitiatingHeapOccupancyPercent` 30/45, `G1HeapRegionSize` 1m/4m.

## 6. Что необходимо реализовать

`OptimizedReportGenerator`: тот же `ReportSummary` без удержания всех заказов.

## 7. Как воспроизвести проблему

```bash
./scripts/run-task.sh 04
```

## 8. Какие готовые тесты запустить

`HeapConfigurationTest`, `HeapPressureExperimentTest`, `HeapExhaustionExperimentTest`, `ReportMemoryUsageTest`, `HumongousAllocationExperimentTest`. После решения: `./mvnw verify -Pacceptance`.

## 9. Какие тесты реализовать самостоятельно

`StudentTask04Test`.

## 10. Какие метрики собрать

Heap used, committed, max, live set после GC, humongous regions, паузы и задержка запросов.

## 11. Какие графики построить

Heap used и committed, live set, паузы для разных Xmx.

## 12. Критерии приемки

Отчёт совпадает с наивной версией. Потребление памяти подготовленного сценария ниже. OOM фиксируется в дочернем процессе, вместе с heap dump, если он запрошен.

## 13. Контрольные вопросы

1. Чем Xms отличается от Xmx?
2. Когда объект становится humongous?
3. Почему live set после GC важнее текущего Heap used?

## 14. Требования к отчёту

Назовите минимальный стабильный Heap и объясните, какой параметр вы меняли в каждом прогоне.
