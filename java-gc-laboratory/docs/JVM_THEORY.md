# Память JVM и сборка мусора

Документ описывает HotSpot JDK 21. Схемы поколений Eden / Survivor / Old относятся к Serial, Parallel и G1. ZGC и Shenandoah устроены иначе, и их нельзя читать по той же картинке.

## Устройство памяти

```mermaid
flowchart LR
  subgraph process [Процесс JVM]
    heap[Java Heap]
    stacks[Стеки platform threads]
    meta[Metaspace]
    code[Code Cache]
    direct[Direct buffers]
    other[Прочая native memory]
  end
```

Heap хранит объекты Java. Stack platform thread хранит кадры: локальные переменные, операнды и адрес возврата. Размер стека задаётся `-Xss`, но это reserved/committed native memory, а не часть Heap. Metaspace хранит метаданные классов. Code Cache хранит скомпилированный JIT-код. Direct memory — это off-heap `ByteBuffer.allocateDirect`. Native Memory Tracking показывает часть native-областей и не покрывает всё, что входит в RSS. Reserved, committed и RSS — разные величины.

## Кадр стека и потоки

Каждый вызов метода создаёт stack frame. Глубокая рекурсия исчерпывает стек и даёт `StackOverflowError`. Виртуальные потоки Java 21 не имеют отдельного фиксированного native stack размера `-Xss` на каждый поток: они монтируются на carrier platform threads. Сравнивать их RSS со стеками platform threads можно только как измерение процесса, а не как «N умножить на Xss».

## GC Roots и достижимость

```mermaid
flowchart TD
  roots[GC Roots: стеки, static, JNI, мониторы]
  obj[Объект]
  roots --> obj
  obj --> child[Поле]
```

Объект жив, пока достижим из корня. Типы ссылок меняют правило, при котором сборщик имеет право очистить ссылку.

```mermaid
flowchart LR
  strong[Strong] --> soft[Soft]
  soft --> weak[Weak]
  weak --> phantom[Phantom]
```

- Strong удерживает объект, пока ссылка существует.
- Soft может быть очищена при нехватке памяти. Политика `-XX:SoftRefLRUPolicyMSPerMB` влияет на срок, но не обещает, что ссылка доживёт до исчерпания Heap.
- Weak очищается, как только объект слабо достижим, даже если Heap свободен. Пока есть сильная ссылка, слабая не очищается.
- `PhantomReference.get()` всегда возвращает null. Фантомная ссылка нужна для очереди, а не для доступа к объекту.
- Очистка ссылки, постановка в `ReferenceQueue` и освобождение памяти объекта — три разных события.

`Reference.reachabilityFence` удерживает объект как минимум до этой точки, чтобы JIT не сделал его недостижимым раньше последней операции.

## Поколения там, где они есть

Serial и Parallel делят молодое поколение на Eden и Survivor и отдельно держат old generation. G1 делит Heap на регионы одинакового размера. Регион может быть Eden, Survivor или Old. Объект крупнее половины региона — humongous, и он занимает отдельные регионы.

```mermaid
flowchart LR
  alloc[Аллокация в TLAB / Eden] --> young[Young collection]
  young --> survivor[Survivor]
  survivor --> promo[Promotion]
  promo --> old[Old region or generation]
```

Гипотеза поколений: большинство объектов умирает молодыми. Возраст объекта растёт, если он переживает сборку. TLAB — локальный буфер потока, чтобы аллокация не брала общий lock. Скорость аллокации и скорость продвижения в old — разные метрики.

ZGC и Shenandoah собирают Heap конкурентно и не используют схему Eden/Survivor как основную модель. Generational ZGC на JDK 21 включается `-XX:+ZGenerational` и публикует отдельные minor/major циклы. Негенерационный ZGC таких поколений не показывает. Логи «ZGC Minor Pauses» нельзя искать подстрокой «ZGC Pauses».

## Барьеры, remembered set, card table

Запись ссылки из старого объекта в молодой должна быть видна сборщику молодого поколения. G1 использует remembered set регионов. Карточная таблица помечает области Heap, где были записи. ZGC и Shenandoah используют load/store barriers другого вида. Барьер — это учёт ссылки, а не пауза сама по себе.

## Stop-the-world и safepoint

```mermaid
sequenceDiagram
  participant App as Потоки приложения
  participant VM as JVM
  App->>VM: запрос safepoint
  Note over App: Time to safepoint
  VM->>App: At safepoint
  Note over VM: GC pause или другая операция
  VM->>App: Leave safepoint
```

STW — интервал, когда прикладные потоки не исполняют Java-код. Конкурентная фаза (Concurrent Mark, Concurrent Relocate) не входит в STW. Safepoint бывает и без GC. Задержка потока может быть планировщиком, блокировкой или `sleep`, поэтому монитор пауз не имеет права называть каждую задержку сборкой мусора. Перекрывающиеся интервалы GC pause и safepoint складываются объединением, а не суммой.

`MaxGCPauseMillis` — цель G1, не гарантия. Adaptive IHOP меняет порог старта смешанных сборок.

## Mark, copy, compact

Mark находит живые объекты. Sweep освобождает мусор на месте. Compact сдвигает живые объекты. Copying collection копирует живые объекты в свободное пространство и оставляет мусор позади; так устроена молодая сборка Serial/Parallel. G1 копирует живые объекты между регионами и уплотняет часть old. ZGC и Shenandoah перемещают объекты конкурентно, используя барьеры.

## Escape analysis и JIT

JIT может не выделять объект, если он не покидает метод: scalar replacement раскладывает его поля в регистры и стек. Это не обещание «объект лежит в Stack». `-XX:+DoEscapeAnalysis` и `-XX:-DoEscapeAnalysis` меняют разрешение анализа. Объект, записанный в поле, возвращённый из метода или переданный другому потоку, обычно escape совершает. Измерения аллокаций нужно делать после прогрева: мёртвый код и константы JIT выбрасывает. Для бенчмарков нужен Blackhole.

## ThreadLocal

```mermaid
flowchart LR
  thread[Thread] --> map[ThreadLocalMap]
  map --> entry[Entry]
  entry --> value[Value]
```

Один `ThreadLocal` в фиксированном пуле удерживает последнее значение каждого потока. Это не обязано расти бесконечно. Динамические `ThreadLocal`, ключи которых уже недостижимы, оставляют stale entries, пока поток жив. Значение нужно снимать в `finally`, в том числе при исключении. Пул без очистки передаёт контекст следующему запросу на том же потоке.

## Кеши и WeakHashMap

```mermaid
flowchart LR
  key[Product key] --> weak[WeakHashMap entry]
  value[ProductMetadata] --> key
```

Если значение держит сильную ссылку на ключ, слабый ключ не становится недостижимым. Слабые ключи и слабые значения — разные модели. `equals` и `hashCode` ключа должны совпадать с моделью идентичности: у `Product` равенство по id.

Очищенная `WeakReference` или `SoftReference` не удаляет ключ из `ConcurrentHashMap`. Пустые ссылки накапливаются, пока их не снимет `ReferenceQueue`.

```mermaid
flowchart TD
  oldRef[Старая ссылка в очереди]
  newRef[Новая ссылка того же ключа]
  oldRef --> drain[drain]
  drain --> keep[Удалять только если в карте всё ещё старый экземпляр]
  newRef --> keep
```

Cache stampede возникает, когда много потоков одновременно видят промах и заново грузят значение. Контракт кеша должен иметь одну загрузку на ключ.

## Утечка

Утечка в Java — это удерживаемая достижимость, которая больше не нужна приложению. Доказательство: тренд live set после сборок, число живых объектов, dominator tree и path to GC roots. Рост Heap Used между сборками сам по себе ничего не доказывает. Shallow heap — размер самого объекта. Retained heap — память, которая освободится, если объект станет недостижимым.

## Native memory

Direct buffer pool, Metaspace и стеки потоков увеличивают RSS при спокойном Heap. ClassLoader, удерживаемый сильной ссылкой, не даёт выгрузить классы. Снятие ссылки делает выгрузку возможной, но `System.gc()` её не гарантирует. Неконтролируемое создание platform threads упирается и в native stack, и в лимиты ОС. Такие эксперименты выполняются в дочернем процессе с лимитом памяти и времени.
