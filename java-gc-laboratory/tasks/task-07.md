# Задание 07. Утечки памяти и кеширование

## 1. Название

Задание 07. Утечки памяти и кеширование (15 баллов).

## 2. Цель

Найти неограниченный кеш, реализовать soft/weak кеш с `ReferenceQueue` и исправить обратную ссылку `WeakHashMap`.

## 3. Теоретическая часть

Очищенная ссылка не удаляет ключ из `ConcurrentHashMap`. Старая ссылка в очереди не должна удалять новую запись того же ключа. `WeakHashMap` не потокобезопасен. Если значение держит ключ, слабый ключ не собирается. Слабые ключи и слабые значения — разные модели.

## 4. Описание исходного поведения

`UnboundedProductCache` растёт вместе с числом товаров. Заготовки `SoftReferenceProductCache` и `WeakReferenceProductCache` не реализованы. `ProductMetadata` хранит `Product`. Рядом лежит `LeakyProductMetadata`: его дефект оставлен как образец.

## 5. Что необходимо исследовать

Полный профиль: 100000 товаров около 10 КБ, 500 RPS, 20% популярных товаров и 80% запросов к ним, Heap 256/512/1024 МБ, G1 и ZGC, 30 минут. Для разработки есть smoke и development. Сравните Strong, Bounded, TTL, Soft, Weak, WeakHashMap и Caffeine на одном контракте. TTL проверяется `ManualClock`, без реального ожидания.

## 6. Что необходимо реализовать

get, put, повторная загрузка очищенного значения, очередь, удаление только устаревшего экземпляра, потокобезопасность и single-flight. `ProductMetadata` не должен удерживать ключ.

## 7. Как воспроизвести проблему

```bash
./scripts/run-task.sh 07
```

Heap dump и Path to GC Roots — `docs/PROFILING_GUIDE.md`.

## 8. Какие готовые тесты запустить

`UnboundedCacheLeakReproductionTest`, `BoundedCacheTest`, `TtlCacheTest`, `SoftReferenceCacheTest`, `WeakReferenceCacheTest`, `WeakHashMapExperimentTest`, `WeakHashMapBackReferenceLeakTest`, `ReferenceQueueCleanupTest`, `ReferenceQueueConcurrencyTest`, `CacheStampedeTest`, `CacheComparisonTest`, `CacheMemoryLeakAcceptanceTest`.

## 9. Какие тесты реализовать самостоятельно

`StudentTask07Test`.

## 10. Какие метрики собрать

Hit ratio, size, live values, cleared references, пустые записи, repository load, Heap, GC pause, request P99.

## 11. Какие графики построить

Hit ratio, размер кеша и Heap до и после очистки очереди.

## 12. Критерии приемки

Ёмкость ограничена. TTL срабатывает по тестовым часам. Очередь не удаляет новую запись. Параллельный промах даёт одну загрузку. Контракт кеша сохраняется.

## 13. Контрольные вопросы

1. Почему SoftReference сама по себе не лечит утечку?
2. Чем слабый ключ отличается от слабого значения?
3. Как возникает cache stampede?

## 14. Требования к отчёту

Объясните цепочку удержания и почему рост Heap Used между сборками недостаточен.
