package ru.moysklad.concurrency.synchronizers;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Блокировка чтения и записи для каталога товаров: много читателей цен,
 * один поток обновления.
 *
 * <p>Политика: предпочтение писателя. Пока есть ожидающий писатель,
 * новый читатель не входит. Это исключает голодание писателя при непрерывном
 * потоке читателей. Повторный захват той же блокировки тем же потоком
 * не поддерживается. Нельзя повышать читателя до писателя.
 *
 * <p>Контракт:
 * <ul>
 *   <li>несколько потоков могут держать чтение одновременно;</li>
 *   <li>писатель только один, и в этот момент читателей нет;</li>
 *   <li>{@link #unlockRead()} и {@link #unlockWrite()} разрешены только владельцу,
 *       иначе {@link IllegalMonitorStateException};</li>
 *   <li>прерывание ожидания завершается {@link InterruptedException}.</li>
 * </ul>
 *
 * <p>Не делегируйте работу {@link java.util.concurrent.locks.ReentrantReadWriteLock}.
 */
public class CustomReadWriteLock {

    private final AtomicInteger readers = new AtomicInteger();
    private final Map<Thread, Integer> readHolders = new ConcurrentHashMap<>();
    private final AtomicReference<Thread> writer = new AtomicReference<>();
    private final AtomicInteger waitingWriters = new AtomicInteger();

    public synchronized void lockRead() throws InterruptedException {
        while (writer.get() != null || waitingWriters.get() > 0)
            wait();
        readers.incrementAndGet();
        readHolders.merge(Thread.currentThread(), 1, Integer::sum);
    }

    public synchronized void unlockRead() {
        Thread self = Thread.currentThread();
        Integer held = readHolders.get(self);
        if (held == null)
            throw new IllegalMonitorStateException("Блокировка чтения не удерживается: " + self.getName());
        readers.decrementAndGet();

        if (held == 1)
            readHolders.remove(self);
        else
            readHolders.put(self, held - 1);

        if (readers.get() == 0)
            notifyAll();
    }

    public synchronized void lockWrite() throws InterruptedException {
        Thread self = Thread.currentThread();
        waitingWriters.incrementAndGet();
        try {
            while (writer.get() != null || readers.get() > 0) {
                wait();
            }
            writer.set(self);
        } finally {
            waitingWriters.decrementAndGet();
            notifyAll();
        }
    }

    public synchronized void unlockWrite() {
        if (writer.get() != Thread.currentThread())
            throw new IllegalMonitorStateException(
                    "Блокировка записи не удерживается: " + Thread.currentThread().getName());
        writer.set(null);
        notifyAll();
    }
}
