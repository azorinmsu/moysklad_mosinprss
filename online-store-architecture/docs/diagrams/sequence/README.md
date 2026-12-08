# Диаграммы последовательности

Десять обязательных сценариев из TASK §10.3. Исходники `.drawio` содержат редактируемые линии жизни, сообщения и фрагменты alt / loop; PNG получены экспортом соответствующих файлов. Все API-коды и статусы здесь — проектируемый контракт.

| Исходник draw.io | Изображение PNG | Сценарий |
|---|---|---|
| [checkout-success.drawio](checkout-success.drawio) | [checkout-success.png](checkout-success.png) | Успешное оформление до подтверждённого резерва |
| [checkout-insufficient-stock.drawio](checkout-insufficient-stock.drawio) | [checkout-insufficient-stock.png](checkout-insufficient-stock.png) | Отказ из-за недостаточного количества |
| [checkout-concurrent.drawio](checkout-concurrent.drawio) | [checkout-concurrent.png](checkout-concurrent.png) | Два покупателя оформляют последнюю единицу |
| [customerorder-create.drawio](customerorder-create.drawio) | [customerorder-create.png](customerorder-create.png) | Создание customerorder через интеграционный порт |
| [customerorder-timeout.drawio](customerorder-timeout.drawio) | [customerorder-timeout.png](customerorder-timeout.png) | Потерян ответ создания, документ мог сохраниться |
| [webhook-redelivery.drawio](webhook-redelivery.drawio) | [webhook-redelivery.png](webhook-redelivery.png) | Повтор вебхука с тем же requestId |
| [cancel-paid.drawio](cancel-paid.drawio) | [cancel-paid.png](cancel-paid.png) | Отмена оплаченного заказа до отгрузки |
| [cancel-vs-shipment.drawio](cancel-vs-shipment.drawio) | [cancel-vs-shipment.png](cancel-vs-shipment.png) | Одновременные отмена и отгрузка |
| [moysklad-unavailable.drawio](moysklad-unavailable.drawio) | [moysklad-unavailable.png](moysklad-unavailable.png) | Недоступность МойСклад и сохранение принятого заказа |
| [sync-recovery.drawio](sync-recovery.drawio) | [sync-recovery.png](sync-recovery.png) | Восстановление синхронизации после простоя |

Все страницы вместе: [sequence-all.drawio](sequence-all.drawio).

## Как читать

- API, фоновый обмен, приёмник и адаптер — компоненты одного Backend из C4; разные линии жизни не превращают их в отдельные микросервисы.
- TX … COMMIT — локальная транзакция PostgreSQL. Сетевой вызов следует после COMMIT, результат фиксируется следующей транзакцией.
- Внешняя операция имеет постоянный id, а поддерживаемое создание — прежний syncId и неизменяемое тело.
- UNKNOWN не равен REJECTED. До сверки сохраняются задания, закреплённые количества и бизнес-gates; истечение execution lease их не снимает.
- Вебхук подтверждается после долговечной записи inbox, до тяжёлой работы; бизнес-факт проверяется чтением Remap.
- Деньги заглушки оплаты и документы paymentin / paymentout — отдельные факты. Компенсация — сохраняемая операция, а не локальный rollback.

## Связь с приёмкой и ADR

| Последовательность | Критерии приёмки | Основные ADR |
|---|---|---|
| checkout-success | AC-ORDER-01, AC-ORDER-04 | 005, 006, 007 |
| checkout-insufficient-stock | AC-ORDER-02 | 004, 005 |
| checkout-concurrent | AC-ORDER-03 | 005, 008 |
| customerorder-create | AC-ORDER-01 | 006, 007, 009 |
| customerorder-timeout | AC-INT-01, AC-CANCEL-01 | 006, 007, 011 |
| webhook-redelivery | AC-INT-02, AC-INT-03, AC-SEC-04 | 006, 009, 011 |
| cancel-paid | AC-CANCEL-03 | 006, 007, 008 |
| cancel-vs-shipment | AC-CANCEL-04 | 007, 008 |
| moysklad-unavailable | AC-SYNC-04, AC-INT-04 | 003, 010, 011 |
| sync-recovery | AC-SYNC-01, AC-SYNC-04 | 003, 010, 011 |

Схемы описывают будущую реализацию. Их экспорт и структурная проверка не означают, что бизнес-сценарии уже пройдены на работающем магазине. Отдельно учтён разрыв mock: requestId воспроизводится тестовым sender, штатная автоматическая доставка текущей заглушки не объявлена исправленной.
