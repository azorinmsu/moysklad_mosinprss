# Технологический стек

Проектный baseline от **07.12.2026**. Это выбор для будущей реализации магазина; `remap-stub` — отдельный предоставленный процесс. Версии не объявляются последними доступными.

| Компонент | Выбор / версия | Причина |
|---|---|---|
| Java | 21 LTS | `BigDecimal`, `java.time`, платформа задания |
| Backend | Spring Boot **3.5.16**, MVC, Security, JDBC | Контроллеры, локальные TX и явные SQL-блокировки; поддерживает Java 21 и JUnit 5 |
| PostgreSQL | Целевая линия **17**, DDL для 17+ | `numeric`, JSONB, FK, частичные UNIQUE, deferred guards, GIN; SQL отдельно проверен на 18.7 |
| Данные | Spring JDBC, JDBC driver из BOM Boot 3.5.16 | Явный порядок locks и batch upsert; ORM в первую версию не вводится |
| Миграции | Flyway **11.7.2**, модуль PostgreSQL | История схемы и отдельный migration-job |
| Сборка | Maven **3.9.9**, wrapper | Одинаковая версия локально и в CI; effective POM фиксирует зависимости |
| Внешний HTTP | Spring RestClient, JDK HTTP client Java 21 | Один адаптер; gzip, TLS, таймаут ≤ 10 с; повтор контролирует runner |
| Контракт | OpenAPI **3.1.0**, JSON Schema 2020-12 | Подготовленные API; десятичные строки RUB |
| Тесты | JUnit Jupiter **5.12.2**, Testcontainers **1.21.4** | Реальный PostgreSQL и два backend для гонок; fault injection stub |
| Контейнеры | Docker Engine линия **28**, Compose plugin **2** | Один mock-стенд; patch и digest фиксируются при создании поставки |
| Frontend | Статические HTML/CSS/JavaScript и reverse proxy | Работа по OpenAPI без отдельного server-side frontend |
| Диаграммы | draw.io BPMN 2.0 и `.bpmn`; PlantUML для автоматов/ER, `.drawio` для C4/sequence | Редактируемые источники и SVG/PNG; renderer фиксируется сборкой экспорта |
| Метрики | Actuator, Micrometer **1.15.12**, JSON-логи | HTTP/SQL/Remap, возраст очереди и свежесть; без обязательного отдельного сервера метрик |
| Кэш / брокер | Не вводятся | Локальная проекция и очередь PostgreSQL по ADR-001/002/007 |
| Remap stub | Java **21**, Spring Boot **4.1.1**, порт **8088** | Прочитано из [pom.xml заглушки](../../../remap-stub/pom.xml); связь по HTTP, не общей библиотекой |

Boot и управляемые зависимости сверены по [требованиям](https://docs.spring.io/spring-boot/3.5/system-requirements.html) и [BOM](https://docs.spring.io/spring-boot/3.5/appendix/dependency-versions/coordinates.html). Для Docker, образов Java/PostgreSQL и экспорта зафиксирована линия: точных digest пока нет, runnable-поставка магазина ещё не создана. Перед реализацией проверяются поддержка Flyway целевой PostgreSQL и обновления зависимостей; таблица не заменяет проверку сборки.

Деньги: `BigDecimal` ↔ PostgreSQL `numeric`, без `float/double`, единица хранения — рубль. Секреты передаются окружением/файлом вне Git. Mock не упрощает доменные проверки. Обоснование отсутствия Redis и брокера — [ADR-001](../adr/ADR-001-architecture-style.md).
