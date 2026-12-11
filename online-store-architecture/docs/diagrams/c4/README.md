# Диаграммы C4

Завершённые проектные схемы по ADR-001–011. Это документация будущей реализации, не результат прогона работающего магазина.

| Исходник draw.io | Изображение PNG | Представление |
|---|---|---|
| [system-context.drawio](system-context.drawio) | [system-context.png](system-context.png) | System Context: люди, магазин, внешние системы |
| [container.drawio](container.drawio) | [container.png](container.png) | Container: Frontend, Backend, PostgreSQL и изображения |
| [component.drawio](component.drawio) | [component.png](component.png) | Component: раскрыт один Backend, порт и адаптер разделены |
| [deployment.drawio](deployment.drawio) | [deployment.png](deployment.png) | Deployment: учебный стенд, mock / real, секреты и второй Backend |

Каждый `.drawio` — самостоятельный XML с редактируемыми фигурами и подписями. PNG экспортирован из этого же исходника; объединённый файл [c4-all.drawio](c4-all.drawio) содержит четыре страницы. Deployment — дополнительное представление C4, а не четвёртый уровень Code.

## Принятые границы

- Один выпускаемый Backend: пользовательский HTTP, бизнес-модули и фоновые задачи. Пулы ограничены отдельно; брокер и распределённый кэш первой версии не вводятся.
- PostgreSQL хранит бизнес-факты, сессии, idempotency keys, outbox / inbox, gates, leases и аудит. Outbox / inbox не самостоятельные сервисы.
- Каталог и публичные копии изображений локальны. Просмотр страницы не вызывает Remap.
- МойСклад владеет учётными документами и остатками. В mock его API заменяет предоставленный remap-stub. Заглушка оплаты владеет денежными результатами, она не равна paymentin.
- Домен обращается к MoySkladPort. Адаптер реализует порт, переводит модели и использует заданный извне base-url. Только он знает JSON Remap.
- Внешние изменения — после локального COMMIT; их неизвестные исходы требуют сверки. Локальные gates не блокируют продажи другого канала.
- Web UI обозначен JavaScript / HTML / CSS без выбора отдельного фреймворка. Java / Spring Boot и PostgreSQL соответствуют рекомендуемому стеку задания; версии фиксируются отдельно в technology-stack.md.

## Ограничение mock

Текущий WebhookBus не добавляет requestId в URI автоматической доставки. Строгий приёмник его требует. Для сценария дедупликации применяется явный HTTP replay с телом и requestId из истории заглушки; автоматический redeliver не объявлен соответствующим real. См. ADR-009 и security-design.md. Исходный процесс заглушки не меняется.

Связанные документы: [решения ADR](../../adr/README.md), [владение данными](../../architecture/data-ownership.md), [последовательности](../sequence/README.md).
