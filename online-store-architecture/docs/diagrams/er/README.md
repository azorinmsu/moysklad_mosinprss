# ERD Task9

Актуальная сокращённая модель: **18 таблиц**, 35 FK, 10 enum. Денежные поля — рубли, numeric(19,6) для цены, numeric(19,2) для итога; Java BigDecimal.

| Артефакт | Назначение |
|---|---|
| [online-store.dbml](../../database/online-store.dbml) | Основной редактируемый источник ERD |
| [create-schema.sql](../../database/create-schema.sql) | Создание PostgreSQL-схемы shop, ограничений и индексов |
| [conceptual.puml](conceptual.puml), [PNG](conceptual.png), [SVG](conceptual.svg) | Концептуальное представление |
| [logical.puml](logical.puml), [SVG](logical.svg) | Логический состав 18 таблиц |
| [physical.puml](physical.puml), [SVG](physical.svg) | Типы и связи физической модели |

Справочник таблиц, сокращение прежней модели, ограничения JSON/агрегатов и инструкция SQL — [data-model.md](../../database/data-model.md). Индексы — [indexes.md](../../database/indexes.md). API — [описание](../../../api/README.md). Публикация модели на внешнем сайте не требуется.
