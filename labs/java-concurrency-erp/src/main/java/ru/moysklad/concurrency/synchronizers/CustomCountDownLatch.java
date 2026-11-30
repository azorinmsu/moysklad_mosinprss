package ru.moysklad.concurrency.synchronizers;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Защёлка обратного отсчёта для ожидания загрузки остатков со всех складов.
 *
 * <p>Контракт:
 * <ul>
 *   <li>{@link #await()} и {@link #await(long, java.util.concurrent.TimeUnit)} блокируют поток,
 *       пока счётчик не станет нулём;</li>
 *   <li>несколько ожидающих потоков освобождаются вместе;</li>
 *   <li>{@link #countDown()} уменьшает счётчик, на нуле будит всех ожидающих и дальше не уходит в минус;</li>
 *   <li>прерывание ожидающего потока завершает ожидание с {@link InterruptedException};</li>
 *   <li>таймаут возвращает {@code false}, если счётчик ещё не ноль, и {@code true}, если дождались;</li>
 *   <li>ложные пробуждения не отпускают поток раньше нуля.</li>
 * </ul>
 *
 * <p>Не делегируйте работу {@link java.util.concurrent.CountDownLatch}.
 * Допустимы {@code synchronized}, {@code wait}, {@code notifyAll}.
 */

// переписал через локи
public class CustomCountDownLatch {

    private final ReentrantLock lock = new ReentrantLock();
    private final Condition opened = lock.newCondition();
    private volatile long count;

    public CustomCountDownLatch(int count) {
        if (count < 0)
            throw new IllegalArgumentException("count < 0");

        this.count = count;
    }

    public void await() throws InterruptedException {
        lock.lockInterruptibly();
        try {
            while (count > 0)
                opened.await();
        } finally {
            lock.unlock();
        }
    }

    public boolean await(long timeout, TimeUnit unit) throws InterruptedException {
        long remaining = unit.toNanos(timeout);
        lock.lockInterruptibly();
        try {
            while (count > 0) {
                if (remaining <= 0)
                    return false;
                remaining = opened.awaitNanos(remaining);
            }
            return true;
        } finally {
            lock.unlock();
        }
    }

    public void countDown() {
        lock.lock();
        try {
            if (count > 0) {
                count--;
                if (count == 0)
                    opened.signalAll();
            }
        } finally {
            lock.unlock();
        }
    }

    public long getCount() {
        lock.lock();
        try {
            return count;
        } finally {
            lock.unlock();
        }
    }
}
