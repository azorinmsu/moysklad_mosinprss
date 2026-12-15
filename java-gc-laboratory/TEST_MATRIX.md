# Матрица требований и тестов

| Requirement ID | Task | Test class | Test method | Тип | Исходная реализация | После патча | Метрика | Критерий |
|---|---|---|---|---|---|---|---|---|
| TASK-01-01 | 01 | StrongReferenceTest | shouldRetainStronglyReachableObject | unit | PASS | PASS | reachability | объект доступен по сильной ссылке |
| TASK-01-02 | 01 | WeakReferenceExperimentTest | shouldObserveWeakReferenceClearingWithoutHeapExhaustion | jvm-experiment | PASS или INCONCLUSIVE | то же | cleared | INCONCLUSIVE не подтверждает гипотезу |
| TASK-01-03 | 01 | PhantomReferenceExperimentTest | shouldReturnNullFromPhantomReferenceGet | unit | PASS | PASS | get() | всегда null |
| TASK-02-01 | 02 | GcLogParserTest | shouldDistinguishConcurrentGcPhaseFromPause | unit | PASS | PASS | kind | concurrent не pause |
| TASK-02-02 | 02 | StwCalculatorTest | shouldNotDoubleCountOverlappingPauseEvents | unit | PASS | PASS | union ns | перекрытие не суммируется |
| TASK-02-03 | 02 | NonGcPauseExperimentTest | shouldNotClassifyEveryThreadDelayAsGcPause | unit | PASS | PASS | cause | sleep не равен GC |
| TASK-03-01 | 03 | GarbageCollectorAvailabilityTest | shouldReportUnsupportedCollectorExplicitly | unit | PASS | PASS | status | неизвестный сборщик не молчит |
| TASK-03-02 | 03 | ExperimentConfigurationConsistencyTest | shouldUseIdenticalWorkloadForEachCollector | unit | PASS | PASS | workload | одинаковый профиль |
| TASK-04-01 | 04 | HeapExhaustionExperimentTest | shouldCaptureOutOfMemoryErrorInChildJvm | jvm-experiment | PASS | PASS | oom | только дочерняя JVM |
| TASK-04-02 | 04 | HeapOptimizationAcceptanceTest | shouldGenerateIdenticalReportAfterOptimization | acceptance | FAIL | PASS | checksum | отчёт совпадает |
| TASK-04-03 | 04 | HeapOptimizationAcceptanceTest | shouldReduceReportMemoryConsumption | acceptance | FAIL | PASS | allocated bytes | меньше подготовленного сценария |
| TASK-05-01 | 05 | AllocationOptimizationAcceptanceTest | shouldReduceAllocationsAfterOptimization | acceptance | FAIL | PASS | bytes/op | не выше 70% |
| TASK-05-02 | 05 | AllocationOptimizationAcceptanceTest | shouldProcessFileWithoutLoadingEntireContent | acceptance | FAIL | PASS | buffer | не весь файл |
| TASK-06-01 | 06 | RecursiveTraversalExperimentTest | shouldReproduceStackOverflowInChildJvm | jvm-experiment | PASS | PASS | SOE | дочерняя JVM |
| TASK-06-02 | 06 | IterativeTraversalAcceptanceTest | shouldTraverseDeepTreeWithoutStackOverflow | acceptance | FAIL | PASS | count | 100000 узлов |
| TASK-07-01 | 07 | UnboundedCacheLeakReproductionTest | shouldReproduceUnboundedCacheGrowth | reproduction | PASS | PASS | size | рост подтверждён |
| TASK-07-02 | 07 | BoundedCacheTest | shouldNotExceedConfiguredCacheCapacity | unit | PASS | PASS | size | ёмкость |
| TASK-07-03 | 07 | SoftReferenceCacheTest | shouldNotRemoveNewValueWhenOldReferenceIsEnqueued | acceptance | FAIL | PASS | identity | новая запись жива |
| TASK-07-04 | 07 | CacheStampedeTest | singleFlightKeepsRepositoryLoadAtOne | acceptance | FAIL | PASS | loadCount | одна загрузка |
| TASK-07-05 | 07 | CacheMemoryLeakAcceptanceTest | shouldRemoveBackReferenceLeak | acceptance | FAIL | PASS | retainsKey | ключ не удерживается значением |
| TASK-08-01 | 08 | ThreadLocalRetentionReproductionTest | shouldReproduceContextLeakBetweenRequests | reproduction | PASS | FAIL после исправления | order id | исходный дефект виден |
| TASK-08-02 | 08 | ThreadLocalCleanupAcceptanceTest | shouldRemoveContextAfterException | acceptance | FAIL | PASS | context | null после исключения |
| TASK-09-01 | 09 | DirectMemoryLeakReproductionTest | shouldObserveStableHeapDuringDirectMemoryGrowth | reproduction | PASS | PASS | heap delta | Heap не объясняет RSS |
| TASK-09-02 | 09 | DirectBufferCleanupAcceptanceTest | shouldRespectDirectMemoryBudgetAfterOptimization | acceptance | FAIL | PASS | direct used | память возвращена |
| TASK-09-03 | 09 | ThreadPoolOptimizationAcceptanceTest | shouldLimitNumberOfWorkerThreads | acceptance | FAIL | PASS | pool size | фиксированный пул |
| TASK-10-01 | 10 | ProductionBusinessLogicTest | shouldPreserveOrderProcessingBusinessLogic | unit | PASS | PASS | total | price * quantity |
| TASK-10-02 | 10 | ProductionWorkloadReproductionTest | shouldReproduceProductionPerformanceProblems | reproduction | PASS | FAIL после исправления | cache, threads | дефект виден |
| TASK-10-03 | 10 | ProductionMemoryStabilityTest | shouldMaintainStableRetainedMemory | acceptance | FAIL | PASS | cache size | рост ограничен |
| TASK-10-04 | 10 | ProductionLatencyAcceptanceTest | shouldMaintainRequestLatencyWithinBudget | performance | не в обычной сборке | то же | latency | абсолютный порог только при `-Dlab.enforce.slo=true` |

Исследовательские тесты не обязаны падать на исходной версии.
