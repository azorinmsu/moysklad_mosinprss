# BPMN 2.0 — процессы Task9

Дата: **07.12.2026**. Все восемь процессов перерисованы средствами draw.io с фигурами набора **BPMN 2.0**. Добавлены два общих подпроцесса; прежние четыре пустых PlantUML-файла заменены моделями. C4, ERD, sequence и автоматы сохраняют свои нотации — они не подменены BPMN.

Основной редактируемый комплект: [bpmn-all.drawio](bpmn-all.drawio), 10 страниц. Импорт в BPMN-редактор: [bpmn-all.bpmn](bpmn-all.bpmn). Файлы `.bpmn` — настоящий XML BPMN 2.0 с DI, а не переименованный XML draw.io. `isExecutable=false`: это аналитические модели без готовой реализации задач/выражений движка.

| Процесс | draw.io | BPMN XML | PNG | SVG |
|---|---|---|---|---|
| BP-01. Синхронизация каталога | [catalog-sync.drawio](catalog-sync.drawio) | [catalog-sync.bpmn](catalog-sync.bpmn) | [catalog-sync.png](catalog-sync.png) | [catalog-sync.svg](catalog-sync.svg) |
| BP-02. Синхронизация остатков | [stock-sync.drawio](stock-sync.drawio) | [stock-sync.bpmn](stock-sync.bpmn) | [stock-sync.png](stock-sync.png) | [stock-sync.svg](stock-sync.svg) |
| BP-03. Оформление заказа | [checkout.drawio](checkout.drawio) | [checkout.bpmn](checkout.bpmn) | [checkout.png](checkout.png) | [checkout.svg](checkout.svg) |
| BP-04. Оплата | [payment.drawio](payment.drawio) | [payment.bpmn](payment.bpmn) | [payment.png](payment.png) | [payment.svg](payment.svg) |
| BP-05. Резервирование | [reservation.drawio](reservation.drawio) | [reservation.bpmn](reservation.bpmn) | [reservation.png](reservation.png) | [reservation.svg](reservation.svg) |
| BP-06. Комплектация и отгрузка | [shipment.drawio](shipment.drawio) | [shipment.bpmn](shipment.bpmn) | [shipment.png](shipment.png) | [shipment.svg](shipment.svg) |
| BP-07. Отмена остатка | [cancellation.drawio](cancellation.drawio) | [cancellation.bpmn](cancellation.bpmn) | [cancellation.png](cancellation.png) | [cancellation.svg](cancellation.svg) |
| BP-08. Возврат товара и денег | [return.drawio](return.drawio) | [return.bpmn](return.bpmn) | [return.png](return.png) | [return.svg](return.svg) |
| SP-02. Проверка предложения | [quote-validation.drawio](quote-validation.drawio) | [quote-validation.bpmn](quote-validation.bpmn) | [quote-validation.png](quote-validation.png) | [quote-validation.svg](quote-validation.svg) |
| SP-01. Устойчивая внешняя операция | [external-operation.drawio](external-operation.drawio) | [external-operation.bpmn](external-operation.bpmn) | [external-operation.png](external-operation.png) | [external-operation.svg](external-operation.svg) |

## Нотация и чтение

- Пул магазина содержит процесс; МойСклад, платёжная заглушка, покупатель/администратор показаны отдельными участниками. Внешние пулы закрыты: внутренние бизнес-процессы провайдеров не выдумываются.
- Внутри пула — сплошной sequence flow; между участниками — пунктирный message flow с пустым начальным кружком и открытой стрелкой. Sequence flow не пересекает границу пула.
- Использованы service/user/business-rule/send/receive tasks, XOR и AND gateways, стартовые/конечные события, события сообщений и таймеров, interrupting error boundary и non-interrupting timer boundary, call activity и последовательный multi-instance.
- Толстая рамка и маркер `+` — call activity с `calledElement`, определённым в том же BPMN-файле. У каждого отдельного `.bpmn` приложены нужные общие процессы и их DI: вызовы не ссылаются на отсутствующие определения.
- Ошибка на границе перехватывает `BUSINESS_REJECTED`: доказанный отказ конкретного шага. Сетевой timeout или отсутствие ответа сами по себе не являются этим отказом. Они остаются UNKNOWN внутри SP-01.
- Не прерывающий таймер >5 мин создаёт отдельную ветку инцидента и не отменяет основную работу. Обычный end этой ветки не является terminate end всего заказа. Cancel end/event не используется как бытовая отмена: BPMN Cancel относится к transaction subprocess.
- Компенсация реализована отдельными сохраняемыми шагами освобождения резерва/refund/paymentout. Локальный rollback и компенсация не приписываются внешней системе как XA.

Для редактирования дополнительных фигур в web draw.io: «Больше фигур» → «Бизнес» → «BPMN 2.0». В файлах уже используются `mxgraph.bpmn.*`, поэтому прямоугольники не заменяют семантические маркеры. Оригиналы файлов открываются через File → Open from Device; страницы выбираются снизу.

## Согласованные правила

BP-03 показывает жизненный цикл quote и отдельного принятия orders: READY quote действует 5 мин, приём команды возвращает 202 после commit, оплата открывается после BP-05. Первые две параллельные проверки вынесены в SP-02; AND-join ждёт обе. Один склад обслуживает весь заказ.

BP-05 записывает gate до HTTP и подтверждает документ/остаток; только доказанный отказ позволяет завершить без резерва. Deadline оплаты 15 мин сохраняется. В BP-07 scheduler раз в минуту ищет истёкшие записи; неизвестная оплата выясняется до освобождения резерва. BP-07 имеет none-start для вызова компенсации из оплаты; timer-start запускает самостоятельную проверку сроков.

BP-04 сохраняет денежный факт отдельно от paymentin. Late success при начавшейся отмене ведёт к BP-07; ошибка компенсации возвращает именно в компенсацию, а не разрешает исполнение. BP-06 различает подтверждённый demand и физический handover; частичная отгрузка не закрывает весь заказ.

BP-08 привязан к одной переданной отгрузке, поддерживает частичные количества и отдельные товарный/денежный/учётный шаги. После ошибки выбирается неподтверждённый шаг: успешный salesreturn не выполняется ещё раз ради paymentout. Денежное обязательство сохраняется при отказе провайдера.

Синхронизация выполняется каждые 4 мин с overlap 2 мин, полный run запускается каждые 23 ч с целью завершённого покрытия ≤24 ч. Четыре stockType не считаются одним атомарным snapshot. Cursor продвигается после полного покрытия; null не становится нулём. Изображения — отдельная низкоприоритетная работа.

SP-01 параметризован сохранёнными provider/kind/id/body. Каждый экземпляр multi-instance получает отдельную дочернюю operation со своим постоянным id; четыре stockType не отправляются как разные body одного id. Подтверждённый результат возвращается из БД без нового HTTP; незавершённое создание после сбоя сначала сверяется. Любой транспортный сбой GET lookup нормализуется в «исход не установлен»; доказанная ошибка данных не повторяется слепо. Срок backoff берётся из next_attempt_at, а возраст — от сохранённого начала операции, не от последнего retry.

При restart оркестратор возобновляет текущий неподтверждённый шаг. Возврат к началу рисунка не означает новую оплату/создание: результаты дочерних операций и ключи остаются в БД. Административное исправление доказанно отвергнутого body — отдельная согласованная операция, а не изменение frozen payload уже отправленной команды.

## Источники и проверка

Нотация: [OMG BPMN 2.0.2](https://www.omg.org/spec/BPMN/2.0.2/). Фигуры найдены и модели переданы через плагин draw.io. Визуальный экспорт выполнен draw.io Desktop 31.7.0 в headless-режиме, PNG/SVG относятся к тем же `.drawio`. После создания фигур локальный скрипт разводит соединители вокруг задач/подписей и синхронизирует эти координаты с BPMN DI; топология остаётся прежней.

[process-models.json](process-models.json) фиксирует узлы/потоки; [генератор](../../../scripts/build-bpmn-models.py) создаёт обе формы из одной спецификации; [разводка соединителей](../../../scripts/route-bpmn-edges.py) меняет только геометрию. Проверяется XSD BPMN, уникальность id, наличие calledElement, границы message/sequence flows, ссылки событий, достижимость узлов и соответствие двух графов. Это проверка артефактов и части семантики, не доказательство завершимости любой будущей реализации и не запуск процесса в Camunda. Итоговый протокол — [проверка комплекта](../../verification/final-verification.md).
