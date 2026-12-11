package dev.gclab.nativemem;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Baseline starts a new platform thread for every accepted task and never stops it. */
public final class ThreadLeakSimulator implements AutoCloseable {
    private final List<Thread> threads = new ArrayList<>();
    private final AtomicInteger started = new AtomicInteger();

    public int startUncontrolled(int count) {
        for (int i = 0; i < count; i++) {
            Thread thread = new Thread(() -> {
                try {
                    Thread.sleep(60_000);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                }
            }, "uncontrolled-" + started.incrementAndGet());
            thread.setDaemon(true);
            thread.start();
            threads.add(thread);
        }
        return threads.size();
    }

    public ExecutorService createControlled(int limit) {
        throw new UnsupportedOperationException(
                "TODO: верните пул фиксированного размера и останавливайте его в close()");
    }

    public int liveThreads() {
        int live = 0;
        for (Thread thread : threads) {
            if (thread.isAlive()) {
                live++;
            }
        }
        return live;
    }

    @Override
    public void close() {
        for (Thread thread : threads) {
            thread.interrupt();
        }
        for (Thread thread : threads) {
            try {
                thread.join(200);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        }
        threads.clear();
    }

    public static boolean awaitTermination(ExecutorService executor) throws InterruptedException {
        executor.shutdown();
        return executor.awaitTermination(2, TimeUnit.SECONDS);
    }
}
