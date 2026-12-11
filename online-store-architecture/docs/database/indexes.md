# Индексы сокращённой модели

Основная схема — [DBML](online-store.dbml); исполняемые ограничения — [create-schema.sql](create-schema.sql). Ниже перечислены фактически созданные дополнительные индексы. PK и UNIQUE также создают индексы автоматически.

| Таблица | Столбцы | Вид / условие | Запрос |
|---|---|---|---|
| `categories` | `parent_id` | B-tree | выборка дочерних строк и проверка принадлежности |
| `products` | `kind, moysklad_id` | UNIQUE | категория, импорт, варианты и артикул |
| `products` | `category_id, archived, name` | B-tree | категория, импорт, варианты и артикул |
| `products` | `parent_product_id` | B-tree | категория, импорт, варианты и артикул |
| `products` | `article` | B-tree | категория, импорт, варианты и артикул |
| `stock` | `product_id, warehouse_id` | PK | одна пара позиции/склада и владелец gate |
| `stock` | `gate_operation_id` | B-tree | одна пара позиции/склада и владелец gate |
| `cart_items` | `user_id, product_id` | PK | выборка дочерних строк и проверка принадлежности |
| `orders` | `user_id, created_at` | B-tree | история покупателя и зависшие заказы |
| `orders` | `status, updated_at` | B-tree | история покупателя и зависшие заказы |
| `order_items` | `order_id` | B-tree | выборка дочерних строк и проверка принадлежности |
| `order_items` | `id, order_id` | UNIQUE | выборка дочерних строк и проверка принадлежности |
| `order_history` | `order_id, order_version` | UNIQUE | выборка дочерних строк и проверка принадлежности |
| `payments` | `order_id` | B-tree | попытки и предел успешной оплаты |
| `payments` | `id, order_id` | UNIQUE | попытки и предел успешной оплаты |
| `payments` | `order_id` | UNIQUE WHERE confirmed_at IS NULL AND rejected_at IS NULL | попытки и предел успешной оплаты |
| `payments` | `order_id` | UNIQUE WHERE confirmed_at IS NOT NULL | попытки и предел успешной оплаты |
| `shipments` | `order_id` | B-tree | выборка дочерних строк и проверка принадлежности |
| `shipments` | `id, order_id` | UNIQUE | выборка дочерних строк и проверка принадлежности |
| `shipment_items` | `shipment_id, order_item_id` | UNIQUE | выборка дочерних строк и проверка принадлежности |
| `shipment_items` | `id, shipment_id, order_id` | UNIQUE | выборка дочерних строк и проверка принадлежности |
| `return_requests` | `shipment_id` | B-tree | выборка дочерних строк и проверка принадлежности |
| `return_requests` | `id, shipment_id, order_id` | UNIQUE | выборка дочерних строк и проверка принадлежности |
| `return_items` | `return_request_id, shipment_item_id` | UNIQUE | выборка дочерних строк и проверка принадлежности |
| `refunds` | `payment_id` | B-tree | выборка дочерних строк и проверка принадлежности |
| `integration_operations` | `idempotency_scope, kind, idempotency_key` | UNIQUE | дедупликация, готовые задания, восстановление заказа |
| `integration_operations` | `state, next_attempt_at` | B-tree | дедупликация, готовые задания, восстановление заказа |
| `integration_operations` | `order_id` | B-tree | дедупликация, готовые задания, восстановление заказа |
| `integration_operations` | `parent_operation_id` | B-tree | дедупликация, готовые задания, восстановление заказа |
| `webhook_messages` | `provider, request_id` | UNIQUE | дубль пачки и очередь обработки |
| `webhook_messages` | `state, next_attempt_at` | B-tree | дубль пачки и очередь обработки |

Отдельно создан GIN по `to_tsvector('simple', name || article || description)` для локального полнотекстового поиска. Запрос должен использовать то же выражение; поиск произвольной подстроки не следует из GIN tsvector и потребует отдельного решения. На объёме 100 000 карточек планы и p95 проверяются нагрузкой; наличие индекса не объявляется измеренным результатом.

Частичные UNIQUE payments(order_id) с условиями `confirmed_at IS NULL AND rejected_at IS NULL` и `confirmed_at IS NOT NULL` не изображаются предикатом обычного DBML index. Они находятся в SQL. UNKNOWN не устанавливает rejected_at и не освобождает активную попытку. Успешные и открытые refunds делят один лимит, поэтому удаление отклонённого обязательства для обхода лимита запрещено.
