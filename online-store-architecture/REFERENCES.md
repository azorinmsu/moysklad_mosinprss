# Источники

Факты в `TASK.md` сверены 26 ноября 2026 года с репозиторием документации Remap API 1.2, ветка `pre_release`. В тот же день HTML-страница `https://dev.moysklad.ru/doc/api/remap/1.2/` у части запросов возвращала сообщение «Ошибка загрузки документа». Источником текста правил принят репозиторий документации. Перед проектированием студент открывает опубликованную документацию и дописывает ниже свою дату сверки.

Дата дополнительной сверки: **07.12.2026**. Портал вернул оболочку без текста разделов, поэтому актуальные тексты прочитаны по raw-файлам официального репозитория `moysklad/api-remap-1.2-doc`, ветка `pre_release`. Проверены `_restrictions.md`, `_general.md`, `_errors.md`, `reports/_report_stock.md`, справочники product/variant/productFolder/counterparty/images/webhook/webhookstock и документы customerOrder/demand/sales_return/payment_in/payment_out. Это чтение первичной документации; вызовы реального аккаунта и его тариф не проверялись.

Основные уточнения: обычный пользовательский запрос с 01.12.2026 весит 4; расширенные stock-отчёты весят 5 независимо от входа; краткий отчёт непагинируемый и возвращает один stockType; real bystore группирует склады внутри ассортиментной строки. Результат отражён в [конспекте API](docs/integration/moysklad-api.md) и [расчёте](docs/integration/api-load-budget.md).

Если опубликованный текст разошёлся с заданием, в силе опубликованная документация. Расхождение кратко фиксируется в `docs/integration/moysklad-api.md`.

## Официальная документация Remap API 1.2

| Тема | Куда смотреть |
|---|---|
| Портал | https://dev.moysklad.ru/doc/api/remap/1.2/ |
| Исходники документации | https://github.com/moysklad/api-remap-1.2-doc , ветка `pre_release` |
| Ограничения, вес запроса, автоотключение | `md/_restrictions.md` в репозитории документации; раздел «Ограничения» опубликованной документации |
| Аутентификация, `gzip`, `meta`, ошибки, `syncId`, `expand`, `fields`, пагинация, корзина | `md/_general.md` |
| Справочник кодов ошибок, в том числе 1049, 1073, 17003, 22004, 3042 | `md/_errors.md` |
| Товар, артикул, штрихкоды, цены, архив, изображения | `md/dictionaries/_product.md` |
| Модификация и характеристики | `md/dictionaries/_variant.md` |
| Группа товаров | `md/dictionaries/_productFolder.md` |
| Ассортимент и бета-заголовок | `md/dictionaries/_assortment.md`, заголовок `X-Lognex-Remap-Beta-Feature` в общих сведениях |
| Изображения и срок ссылки | `md/dictionaries/_images.md` и раздел про ссылки на файлы в общих сведениях |
| Контрагент | `md/dictionaries/_counterparty.md` |
| Организация | `md/dictionaries/_organization.md` |
| Склад | `md/dictionaries/_store.md` |
| Тип цены | `md/dictionaries/_pricetypes.md`; ресурс `context/companysettings/pricetype` |
| Канал продаж | `md/dictionaries/_saleschannel.md` |
| Статусы | `md/dictionaries/_states.md` |
| Вебхуки | `md/dictionaries/_webhook.md` |
| Вебхук остатков | `md/dictionaries/_webhookstock.md` |
| Заказ покупателя | `md/documents/_customerOrder.md` |
| Отгрузка и шаблон `PUT /entity/demand/new` | `md/documents/_demand.md` |
| Возврат покупателя | `md/documents/_sales_return.md` |
| Входящий платёж | `md/documents/_payment_in.md` |
| Исходящий платёж | `md/documents/_payment_out.md` |
| Отчёты остатков | `md/reports/_report_stock.md` |
| Аудит | каталог `md/audit` |

Прямые опубликованные URL имеют вид `https://dev.moysklad.ru/doc/api/remap/1.2/#/...`. Якоря на сайте иногда отличаются от заголовков markdown. Если якорь не открывается, ищите сущность по ключевому слову (`customerorder`, `webhookstock`, `report/stock`).

Статьи поддержки, на которые ссылается сама документация API:

- Остатки: https://support.moysklad.ru/hc/ru/articles/203319073
- Заказы покупателей: https://support.moysklad.ru/hc/ru/articles/203248133
- Отгрузка: https://support.moysklad.ru/hc/ru/articles/203325463
- Платежи: https://support.moysklad.ru/hc/ru/articles/203025346
- Каналы продаж: https://support.moysklad.ru/hc/ru/articles/4403265549585
- Тарифы: https://www.moysklad.ru/subscription/

Эти статьи нужны, чтобы подтвердить влияние проведения документа на остаток. Описание поля `applicable` в справочнике API само по себе не заменяет учётную статью.

## SDK и спецификации

Официальный портал разработчика указывает Java SDK. На 26 ноября 2026 года документация методов SDK открывалась из репозитория https://github.com/moysklad/remap-1.2-java-sdk . Имя репозитория сверьте с актуальной ссылкой на https://dev.moysklad.ru/ : в учебных материалах также встречается `moysklad/java-remap-1.2-sdk`.

SDK и сторонняя OpenAPI-спецификация https://github.com/moysklad/api-remap-1.2-openapi-specification полезны как путеводитель по именам. Контрактом остаётся документация API. Если SDK и документация расходятся, в архитектуре фиксируется документация и версия SDK, на которой расхождение замечено.

В публичное API магазина модели SDK не переносятся.

## Что читать по архитектуре

Материалы ниже про приёмы, а не про готовое решение этого магазина. Наличие статьи не означает, что приём обязателен.

- C4: https://c4model.com/
- Модульный монолит и граница модулей: сравнение студент делает сам; стартовая точка — обзоры Simon Brown (модульный монолит и C4) и Martin Fowler о монолите и микросервисах.
- Идемпотентность API: материалы Мартина Фаулера и документация выбранного HTTP-клиента про повтор небезопасных методов.
- Transactional outbox: обзор паттерна у микросервисных архитектурных каталогов (например, microservices.io, pattern Transactional Outbox) и главы про публикацию событий после `COMMIT`.
- Inbox и идемпотентный потребитель: там же, Idempotent Consumer.
- Saga и компенсация: microservices.io, pattern Saga. Сравните с локальным процессом в одном приложении: отдельный брокер не обязателен.
- Circuit breaker: описание Мартина Фаулера, https://martinfowler.com/bliki/CircuitBreaker.html
- Повтор с экспоненциальной паузой и джиттером: различайте повтор безопасного чтения и повтор создания документа.
- PostgreSQL, блокировки строк: документация `SELECT ... FOR UPDATE` и `FOR NO KEY UPDATE` той версии, которую вы фиксируете в стеке. Обратите внимание, какую строку блокировка не видит, если продажи идут через другой канал.
- Уникальные ограничения как способ поймать гонку: документация PostgreSQL, constraints.
- OpenAPI 3.1: https://spec.openapis.org/oas/v3.1.0
- Наблюдаемость: документация OpenTelemetry по traces, metrics и logs. Подключать весь стек имеет смысл только после ADR.

Учебные тексты не заменяют раздел Remap API. Нельзя переносить в проект лимит «100 запросов за 5 секунд»: это ограничение другого API МойСклад (POS API), не Remap 1.2.

## Как конспектировать

В `docs/integration/moysklad-api.md` для каждого используемого ресурса достаточно:

- метод и путь;
- поля, которые магазин читает или пишет;
- поля только для чтения, которые нельзя присылать как команду;
- ошибка, на которую опирается сценарий;
- ссылка на раздел и дата чтения.

Копировать справочник целиком не нужно. Дословные многостраничные выгрузки документации в репозиторий не входят в результат: это и объём, и вопрос прав на текст документации. Короткая цитата поля с указанием источника допустима, если без неё термин двусмысленен (`quantity` в отчёте и `quantity` в `fields=stock`).
