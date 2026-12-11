# Архитектурные решения

Состояние на 2026-12-04: приняты 11 решений первой версии модульного монолита. Статус `accepted` относится к проектированию; доказательство выполнения задают FR, NFR и критерии приёмки.

| ADR | Решение | Статус |
|---|---|---|
| [ADR-001](ADR-001-architecture-style.md) | Модульный монолит | accepted |
| [ADR-002](ADR-002-catalog-storage.md) | Локальная проекция каталога | accepted |
| [ADR-003](ADR-003-synchronization.md) | Смешанная синхронизация | accepted |
| [ADR-004](ADR-004-data-ownership.md) | Источники истины и разделение фактов | accepted |
| [ADR-005](ADR-005-reservation.md) | Резервирование в учёте с локальной координацией | accepted |
| [ADR-006](ADR-006-idempotency.md) | Идемпотентность команд и уведомлений | accepted |
| [ADR-007](ADR-007-distributed-transactions.md) | Сохранённые операции и компенсации | accepted |
| [ADR-008](ADR-008-concurrency.md) | Координация через PostgreSQL | accepted |
| [ADR-009](ADR-009-moysklad-integration.md) | Порт и адаптер Remap | accepted |
| [ADR-010](ADR-010-external-errors.md) | Классификация ошибок и ограниченные повторы | accepted |
| [ADR-011](ADR-011-reconciliation.md) | Восстановление согласованности после сбоев | accepted |

Решения 001–003 задают структуру и чтение; 004–008 — владение, внешние эффекты и координацию; 009–011 — адаптер, отказы и восстановление.

Изменение решения оформляется новой записью; прежняя сохраняется со статусом `superseded by ADR-...`. Шаблон — [adr-template](../../templates/adr-template.md). Параметры безопасности и сроки хранения определены в [security-design](../security/security-design.md).
