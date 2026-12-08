# API интернет-магазина Task9

Основной контракт: [online-store-openapi.yaml](online-store-openapi.yaml), OpenAPI 3.1. SQL: [create-schema.sql](../docs/database/create-schema.sql), ERD: [online-store.dbml](../docs/database/online-store.dbml). Все пути ниже начинаются с `/api`.

## Формат данных

Деньги передаются строками в рублях: `"199.90"`; цена единицы может иметь до шести знаков (`"199.900000"`). В Java — BigDecimal, в PostgreSQL numeric(19,2)/numeric(19,6). Количество — строка `"2.000000"`, строго положительная для новых строк/приёма; ноль допустим при одобрении отдельной позиции возврата. Округление строки HALF_UP до копейки, заказ — сумма округлённых строк. В адаптере Remap выполняется преобразование в минимальные единицы; внутренний снимок и публичная модель остаются в рублях.

Ответы не содержат внешних UUID, syncId, provider payment id, сырых документов или секретов. Номер заказа — строка, чтобы не терять bigint в JavaScript. Каталог читается из локальной БД. Владение объектом, роль и CSRF проверяются до сохранения команды.

## Общие правила

- CUSTOMER cookie `__Host-ShopSession`; ADMIN cookie `__Host-AdminSession`. Secure, HttpOnly, SameSite=Lax. До входа получить CSRF через GET /auth/csrf?scope=PREAUTH; для обновления токена действующей сессии выбрать scope=CUSTOMER или ADMIN; после входа токен обновляется. Изменения требуют X-CSRF-Token и допустимого Origin/Referer.
- Изменяющие бизнес-команды требуют Idempotency-Key: повтор того же тела возвращает прежний результат/операцию, другое тело —409. Вход, выход и reauth не кэшируют пароль через idempotency.
- Изменение корзины/заказа требует If-Match с ETag последнего GET. Для shipment/return это версия их заказа. При повторе сначала проверяется исходный ключ, затем текущая версия. Без If-Match —428, устаревшая версия —412.
- 202 содержит operationId, локальные orderId/resourceId, Location и Retry-After. Это принятие команды, а не подтверждение денег или документа. Клиент опрашивает GET операции и ресурса; повторяется исходная команда с тем же ключом.
- Нет сессии —401, недостаточная роль/CSRF/reauth —403, чужой объект —404. 409 — ключ/состояние/цена/наличие, 422 — количество/основание, 429 — Retry-After, 503 — запрос не принят без долговечной записи.
- Персональные ответы no-store. Денежные возвраты, оплаченная отмена и разрешение конфликта требуют подтверждения admin-пароля не старше 5 минут. Рабочий пользователь не задаёт себе роль.

## Маршруты

| Метод | Путь | Доступ | Назначение | Успех | Ключ / версия |
|---|---|---|---|---|---|
| GET | `/auth/csrf` | PUBLIC | Получить CSRF-контекст | 200 | — |
| POST | `/auth/register` | PUBLIC | Зарегистрировать покупателя | 201 | — |
| POST | `/auth/login` | PUBLIC | Войти как покупатель | 200 | — |
| POST | `/auth/logout` | CUSTOMER | Выйти из покупательской сессии | 204 | — |
| GET | `/auth/me` | CUSTOMER | Получить свой профиль | 200 | — |
| PATCH | `/auth/me` | CUSTOMER | Изменить свой профиль | 200 | Idempotency-Key |
| POST | `/admin/auth/login` | PUBLIC | Войти как администратор | 200 | — |
| POST | `/admin/auth/logout` | ADMIN | Выйти из административной сессии | 204 | — |
| POST | `/admin/auth/reauthenticate` | ADMIN | Повторно подтвердить пароль | 200 | — |
| GET | `/categories` | PUBLIC | Получить категории | 200 | — |
| GET | `/warehouses` | PUBLIC | Получить доступные склады | 200 | — |
| GET | `/products` | PUBLIC | Получить и найти товары | 200 | — |
| GET | `/products/{productId}` | PUBLIC | Получить карточку и модификации | 200 | — |
| GET | `/products/{productId}/availability` | PUBLIC | Получить наличие по складам | 200 | — |
| GET | `/cart` | CUSTOMER | Получить свою корзину | 200 | — |
| POST | `/cart/items` | CUSTOMER | Добавить количество в корзину | 200 | Idempotency-Key + If-Match |
| PATCH | `/cart/items/{productId}` | CUSTOMER | Установить количество позиции | 200 | Idempotency-Key + If-Match |
| DELETE | `/cart/items/{productId}` | CUSTOMER | Удалить позицию корзины | 200 | Idempotency-Key + If-Match |
| DELETE | `/cart` | CUSTOMER | Очистить корзину | 200 | Idempotency-Key + If-Match |
| POST | `/checkout/quotes` | CUSTOMER | Запросить актуальный расчёт | 202 | Idempotency-Key + If-Match |
| GET | `/checkout/quotes/{quoteId}` | CUSTOMER | Получить расчёт для подтверждения | 200 | — |
| POST | `/orders` | CUSTOMER | Оформить заказ по принятому расчёту | 202 | Idempotency-Key + If-Match |
| GET | `/orders` | CUSTOMER | Получить свои заказы | 200 | — |
| GET | `/orders/{orderId}` | CUSTOMER | Получить состояние своего заказа | 200 | — |
| GET | `/orders/{orderId}/history` | CUSTOMER | Получить историю своего заказа | 200 | — |
| POST | `/orders/{orderId}/cancellations` | CUSTOMER | Отменить неисполненный остаток | 202 | Idempotency-Key + If-Match |
| GET | `/orders/{orderId}/payments` | CUSTOMER | Получить попытки оплаты | 200 | — |
| POST | `/orders/{orderId}/payments` | CUSTOMER | Начать полную оплату заказа | 202 | Idempotency-Key + If-Match |
| GET | `/payments/{paymentId}` | CUSTOMER | Получить состояние оплаты | 200 | — |
| GET | `/orders/{orderId}/shipments` | CUSTOMER | Получить отгрузки заказа | 200 | — |
| GET | `/orders/{orderId}/returns` | CUSTOMER | Получить заявки возврата заказа | 200 | — |
| POST | `/orders/{orderId}/returns` | CUSTOMER | Подать заявку возврата | 202 | Idempotency-Key + If-Match |
| GET | `/returns/{returnId}` | CUSTOMER | Получить состояние заявки возврата | 200 | — |
| GET | `/orders/{orderId}/refunds` | CUSTOMER | Получить возвраты денег | 200 | — |
| GET | `/operations/{operationId}` | CUSTOMER | Получить результат своей команды | 200 | — |
| GET | `/admin/orders` | ADMIN | Получить заказы для исполнения | 200 | — |
| GET | `/admin/orders/{orderId}` | ADMIN | Получить заказ для администратора | 200 | — |
| GET | `/admin/orders/{orderId}/history` | ADMIN | Получить историю решений по заказу | 200 | — |
| GET | `/admin/orders/{orderId}/shipments` | ADMIN | Получить отгрузки для администратора | 200 | — |
| GET | `/admin/orders/{orderId}/payments` | ADMIN | Получить оплаты для администратора | 200 | — |
| GET | `/admin/orders/{orderId}/refunds` | ADMIN | Получить компенсации для администратора | 200 | — |
| POST | `/admin/orders/{orderId}/shipments` | ADMIN | Начать комплектацию и отгрузку | 202 | Idempotency-Key + If-Match |
| POST | `/admin/shipments/{shipmentId}/handover` | ADMIN | Подтвердить передачу товара | 202 | Idempotency-Key + If-Match |
| POST | `/admin/orders/{orderId}/cancellations` | ADMIN + reauth | Отменить остаток заказа администратором | 202 | Idempotency-Key + If-Match |
| GET | `/admin/returns` | ADMIN | Получить заявки возврата | 200 | — |
| GET | `/admin/returns/{returnId}` | ADMIN | Получить заявку для обработки | 200 | — |
| POST | `/admin/returns/{returnId}/decision` | ADMIN | Одобрить или отклонить возврат | 202 | Idempotency-Key + If-Match |
| POST | `/admin/returns/{returnId}/receipt` | ADMIN + reauth | Подтвердить фактический приём возврата | 202 | Idempotency-Key + If-Match |
| POST | `/admin/orders/{orderId}/refunds` | ADMIN + reauth | Создать согласованную денежную компенсацию | 202 | Idempotency-Key + If-Match |
| POST | `/admin/orders/{orderId}/resolve-conflict` | ADMIN + reauth | Зафиксировать решение учётного конфликта | 202 | Idempotency-Key + If-Match |
| POST | `/admin/orders/{orderId}/reconcile` | ADMIN | Запустить адресную сверку заказа | 202 | Idempotency-Key + If-Match |
| GET | `/admin/operations/{operationId}` | ADMIN | Получить безопасное состояние бизнес-операции | 200 | — |
| GET | `/admin/synchronization` | ADMIN | Получить состояние синхронизации | 200 | — |
| POST | `/admin/synchronization/runs` | ADMIN | Запустить синхронизацию или полную сверку | 202 | Idempotency-Key |
| POST | `/webhooks/moysklad/{endpointSecret}` | SERVER | Принять уведомление МойСклад | 204 | — |

## Последовательность покупки

1. Получить CSRF, зарегистрироваться/войти. GET /cart возвращает version и ETag.
2. POST /cart/items увеличивает количество; PATCH задаёт абсолютное. Идемпотентность защищает от двойного добавления, версия — от потерянной правки.
3. POST /checkout/quotes запускает серверную проверку актуальной цены и склада. По operation.resourceId получить quote; READY действует 5 минут. Изменённую цену покупатель принимает отправкой именно этого quoteId.
4. POST /orders с quoteId, cartVersion и If-Match принимает один локальный заказ. Обработчик ещё проверяет текущие условия перед документом. Изменение цены не даёт тихого списания новой суммы: нужен новый расчёт; PENDING-заказ может закончиться FAILED без резерва.
5. Оплата открывается после проверенного резерва. Срок —15 минут. POST /orders/{id}/payments не принимает сумму клиента; UNKNOWN блокирует вторую попытку. PAID сохраняется независимо от учётного платежа.
6. Администратор создаёт shipment на конкретные строки только после оплаты и её учёта. Подтверждённый demand не равен передаче: отдельный handover однократно фиксирует HANDED_OVER. COMPLETED требует передачи всего неотменённого количества.
7. Отмена затрагивает весь неисполненный остаток. Неизвестная shipment сперва сверяется. Принятый возврат по одной отгрузке проходит approval → receipt → товарный документ → денежный refund → учёт. Успех одной ветки не стирается сбоем другой.

## Отображение состояния операции

| Сохранённое состояние | Публичное status |
|---|---|
| NEW | PENDING |
| IN_PROGRESS | PROCESSING |
| UNKNOWN | WAITING |
| CONFIRMED | SUCCEEDED |
| REJECTED | FAILED |
| NEEDS_REVIEW | NEEDS_REVIEW |

Для корневой команды успех означает завершение её бизнес-шагов; успех дочернего HTTP-действия не закрывает автоматически весь заказ. JSON DTO денег/количеств сериализует BigDecimal строкой явно; настройки сериализации по умолчанию не должны превращать контракт в number.

## Пример оформления

```http
POST /api/orders
Cookie: __Host-ShopSession=<session>
X-CSRF-Token: <csrf>
Origin: https://shop.example.com
Idempotency-Key: checkout-demo-0001
If-Match: "3"
Content-Type: application/json

{"quoteId":"10000000-0000-4000-8000-000000000001","cartVersion":3}
```

```json
{"operationId":"10000000-0000-4000-8000-000000000002","orderId":"30000000-0000-4000-8000-000000000001","resourceId":"30000000-0000-4000-8000-000000000001","status":"PENDING","pollUrl":"/api/operations/10000000-0000-4000-8000-000000000002"}
```

## Границы webhook и оплаты

Webhook — самостоятельный межсерверный маршрут, не браузерная сессия. Секрет пути и accountId проверяются до записи. 204 только после фиксации всей пачки либо безопасного дубля. Разные тела под одним requestId дают409. Тело не доказывает учётный факт: дальнейшее чтение строится от доверенного base-url. Текущий mock не добавляет requestId к автоматическому sender; для теста нужен явный HTTP replay, описанный в security-design.md.

Браузер не управляет результатом оплаты. Отдельный внутренний контракт платёжной заглушки — [payment-stub-openapi.yaml](payment-stub-openapi.yaml), polling по серверному ключу. Callback первой версии не вводится, поэтому публичного payment-success endpoint нет.

## Трассировка требований

Каждая операция OpenAPI имеет x-fr-ids и x-required-role. FR-INTEGRATION/FR-SYNC часто выполняются фоновыми шагами и административной сверкой, а не отдельными покупательскими маршрутами. Объекты Remap допустимы только во входном контракте специального webhook. Тестовые входные/выходные примеры размещены в JSON content каждой операции. Поля дополнительных проверок состояния и размеров заданы в description и schemas.
