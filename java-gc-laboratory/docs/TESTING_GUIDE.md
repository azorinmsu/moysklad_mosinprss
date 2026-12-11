# Тестирование

Пять групп.

| Группа | Тег | Где | Исходная версия |
|---|---|---|---|
| Unit | нет | `./mvnw test` | проходит |
| Reproduction | `reproduction` | `-Preproduction` | проходит, если дефект воспроизведён |
| Acceptance | `acceptance` | `-Pacceptance` | падает на неисправленных заданиях |
| JVM experiment | `jvm-experiment` | `-Pjvm-experiments` | PASS, INCONCLUSIVE или UNSUPPORTED |
| Student | `student` и `@Disabled` | исключены | заготовка |
| Performance | `performance` | не входит в обычную сборку | абсолютные SLO не являются unit-порогом |

`INCONCLUSIVE` не подтверждает гипотезу. OOM и исчерпание direct memory запускаются только дочерней JVM через `ForkedJvmRunner`.

Детерминированные тесты кеша вызывают `Reference.clear()` и `Reference.enqueue()`, используют `ManualClock` и не ждут реальный GC. Конкурентный порядок задают барьеры и защёлки.

Порог allocated bytes 30% относится только к подготовленному сценарию задания 5 (`AllocationBudgets.MAX_OPTIMIZED_TO_BASELINE_RATIO`).
