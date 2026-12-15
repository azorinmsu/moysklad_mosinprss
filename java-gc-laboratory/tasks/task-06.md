# Задание 06. Stack и escape analysis

## 1. Название

Задание 06. Stack и escape analysis (10 баллов).

## 2. Цель

Измерить глубину рекурсии, заменить обход на `ArrayDeque` и проверить, когда JIT убирает аллокацию.

## 3. Теоретическая часть

Генератор глубокого дерева итеративный, иначе он упадёт раньше эксперимента. `-Xss` задаёт native stack platform thread. Escape analysis не обещает, что объект окажется в Stack. Виртуальный поток не имеет отдельного фиксированного стека размера `-Xss`.

## 4. Описание исходного поведения

`RecursiveCategoryTraversal` падает с `StackOverflowError` на глубоком дереве. `IterativeCategoryTraversal` в исходной версии не реализован.

## 5. Что необходимо исследовать

`-Xss256k`, `512k`, `1m`, `2m`. Сценарии: объект не покидает метод, пишется в поле, уходит в другой поток, возвращается из метода. Сравните `+DoEscapeAnalysis` и `-DoEscapeAnalysis`. Сравните platform и virtual threads по RSS.

## 6. Что необходимо реализовать

Итеративный обход с тем же числом узлов. Глубина генератора — до 100000.

## 7. Как воспроизвести проблему

```bash
./scripts/run-task.sh 06
```

StackOverflow воспроизводится в дочерней JVM.

## 8. Какие готовые тесты запустить

`CategoryTraversalCorrectnessTest`, `RecursiveTraversalExperimentTest`, `StackSizeExperimentTest`, `IterativeTraversalAcceptanceTest`, `EscapeAnalysisExperimentTest`, `ThreadStackMemoryExperimentTest`, `VirtualThreadComparisonTest`.

## 9. Какие тесты реализовать самостоятельно

`StudentTask06Test`.

## 10. Какие метрики собрать

Максимальная глубина, reserved и committed stack, allocated bytes/op, RSS.

## 11. Какие графики построить

Глубина от `-Xss`, память от числа потоков, рекурсия против итерации.

## 12. Критерии приемки

Дерево из 100000 узлов обходится без `StackOverflowError`. Результат совпадает с рекурсией на безопасной глубине. Если JIT не убрал аллокацию, тест сравнения может быть INCONCLUSIVE.

## 13. Контрольные вопросы

1. Почему генератор дерева не должен быть рекурсивным?
2. Что такое scalar replacement?
3. Почему RSS virtual threads нельзя считать как N умножить на Xss?

## 14. Требования к отчёту

Покажите перенос нагрузки со Stack на Heap у итеративного алгоритма.
