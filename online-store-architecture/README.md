# Архитектура интернет-магазина с МойСклад

Архитектурный комплект: магазин со своей PostgreSQL, локальным каталогом и интеграцией с Remap API 1.2. На этом этапе проектируется система; реализация frontend/backend/payment-stub не требуется. Предоставленный [remap-stub](../remap-stub/README.md) используется по HTTP и не перепроектирован.

Исходная постановка — [TASK.md](TASK.md), критерии — [EVALUATION.md](EVALUATION.md), вопросы — [DEFENSE.md](DEFENSE.md). Эти файлы сохранены. Дата, точные источники и оговорка о ветке документации Remap — [REFERENCES.md](REFERENCES.md).

## Навигация

| Раздел | Готовые материалы |
|---|---|
| Предметная область | [Глоссарий](docs/business/glossary.md), [модель](docs/business/domain-model.md), [9 описаний процессов](docs/business/business-processes.md) |
| Требования | [30 FR](docs/requirements/functional-requirements.md), [20 NFR](docs/requirements/non-functional-requirements.md), [32 сквозных AC](docs/requirements/acceptance-criteria.md) |
| Архитектура | [Обзор и сравнение стилей](docs/architecture/architecture-overview.md), [компоненты](docs/architecture/component-design.md), [развёртывание](docs/architecture/deployment.md), [стек](docs/architecture/technology-stack.md), [владение](docs/architecture/data-ownership.md) |
| Интеграция | [Методы Remap](docs/integration/moysklad-api.md), [синхронизация](docs/integration/synchronization.md), [ошибки](docs/integration/error-handling.md), [12 ситуаций согласованности](docs/integration/consistency.md), [отличия mock/real](docs/integration/api-compatibility-matrix.md) |
| Нагрузка | [Пик, обычный режим и recovery](docs/integration/api-load-budget.md), [допущения](docs/integration/calculations/load-assumptions.json), [результаты](docs/integration/calculations/load-results.json), [скрипт](scripts/calculate-api-load.py) |
| База данных | [18 таблиц DBML](docs/database/online-store.dbml), [SQL создания](docs/database/create-schema.sql), [модель/деньги RUB](docs/database/data-model.md), [индексы](docs/database/indexes.md), [конкурентный доступ](docs/database/concurrency.md) |
| API | [55 операций магазина](api/online-store-openapi.yaml), [описание и примеры](api/README.md), [4 операции payment-stub](api/payment-stub-openapi.yaml), [предоставленный control API Remap stub](api/moysklad-stub-openapi.yaml) |
| Диаграммы | [BPMN 2.0: 8 процессов + 2 общих подпроцесса](docs/diagrams/bpmn/README.md), [C4](docs/diagrams/c4/README.md), [ER](docs/diagrams/er/README.md), [6 автоматов](docs/diagrams/state-machine/README.md), [10 sequence](docs/diagrams/sequence/README.md) |
| Решения | [11 ADR](docs/adr/README.md) с альтернативами, ограничениями и последствиями |
| Безопасность | [Пароли/сессии, RBAC, CSRF, секреты, webhook/SSRF, персональные данные и аудит](docs/security/security-design.md) |
| Наблюдаемость | [Метрики, пороги, корреляция и процедуры](docs/observability/monitoring.md) |
| Тестирование | [Стратегия](docs/testing/test-strategy.md), [59 подробных сценариев](docs/testing/test-scenarios.md), [трассировка FR/NFR/AC](docs/testing/traceability.md) |
| Подготовка к защите | [36 заметок к исходным вопросам](docs/defense/defense-notes.md) |
| Проверка артефактов | [Протокол и ограничения](docs/verification/final-verification.md), [машинный отчёт](docs/verification/final-verification.json) |

## Основные проектные решения

Модульный монолит, одна PostgreSQL, отдельные порты/HTTP adapters. Каталог читается локально: расчётные 200 сессий дают 100 HTTP-запросов/с к магазину и ноль Remap на просмотр. Redis и брокер не введены; устойчивые операции/outbox/inbox, ключи, lease и gates находятся в БД. Два backend используют общий limiter и порядок locks.

Внутри деньги хранятся в рублях как Java BigDecimal / PostgreSQL numeric; JSON использует десятичные строки. Копейки Remap конвертируются только в адаптере. Один заказ выбирает один склад; частичные отгрузки/возвраты сохраняют количества и исходные snapshots. Деньги payment-stub и paymentin/paymentout учёта — раздельные факты.

Приём команды 202 означает долговечное намерение; UNKNOWN не превращается в отказ по таймеру. Stock старше 5 мин закрывает подтверждение оформления. Синхронизация запускается раз в 4 мин с overlap 2 мин, полный run — каждые 23 ч с целевым покрытием ≤24 ч. Ошибка не продвигает checkpoint и не удаляет принятый долг.

Расчётный пик при описанных допущениях — 159,58 Remap-вызова/мин при внутреннем бюджете 180/мин, до 36 единиц/любые 3 с и до четырёх исходящих HTTP. Это наши проектные настройки. Внешние веса сверены с официальным репозиторием pre_release; совпадение с опубликованным порталом/тарифом конкретного аккаунта не подтверждено.

## Диаграммы BPMN

[bpmn-all.drawio](docs/diagrams/bpmn/bpmn-all.drawio) содержит 10 редактируемых страниц. [bpmn-all.bpmn](docs/diagrams/bpmn/bpmn-all.bpmn) — BPMN XML с DI и определениями вызовов. Каждый процесс отдельно сохранён в drawio/bpmn/png/svg; используются фигуры BPMN 2.0, а не только обычные блоки. Пулы, message/sequence flows, gateways, boundary events, таймеры и multi-instance различаются. `isExecutable=false`: аналитические модели не выдаются за готовую поставку для Camunda.

Общие SP-01/SP-02 разворачивают устойчивую внешнюю операцию и параллельную проверку предложения. Каждый multi-instance получает отдельную дочернюю operation со своим постоянным id; frozen body не меняется между повторами этого экземпляра. Подтверждённое при восстановлении не выполняется снова ради следующего шага.

## Воспроизводимые проверки

Из корня этого каталога:

```sh
python3 scripts/calculate-api-load.py --check
python3 scripts/verify-task9.py
```

Вторая команда требует Python и lxml; XML Schema и лицензия включены в scripts/bpmn-xsd. Генераторы `build-bpmn-models.py` и `build-test-specification.py` восстанавливают модели/описания из общей спецификации; визуальный экспорт выполняется draw.io Desktop. После генератора BPMN выполняется `python3 scripts/route-bpmn-edges.py`, затем повторный экспорт изображений draw.io Desktop; меняется только геометрия, не бизнес-переходы.

## Статус результата

Разделы проектирования заполнены, оставшиеся шаблоны находятся только в предназначенных для этого templates/ и ADR-template. Проверки XML/графов/ссылок и арифметики перечислены в протоколе. Тестовые сценарии имеют статус «описан», не PASS: реализация и живые нагрузочные, конкурентные, fault-injection и real-account испытания магазина ещё не выполнялись. Их проведение относится к этапу реализации.

Секреты и рабочий аккаунт в примерах не используются. Mock/real различаются конфигурацией и проверенным контуром; доменные правила одинаковы. Локальная блокировка не объявлена защитой от чужого канала продаж, а commit PostgreSQL — общей транзакцией с МойСклад.
