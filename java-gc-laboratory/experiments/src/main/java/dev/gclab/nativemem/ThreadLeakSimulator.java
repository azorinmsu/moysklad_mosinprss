package dev.gclab.nativemem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public final class ThreadLeakSimulator implements AutoCloseable {
    private final List<Thread> threads = Collections.synchronizedList(new ArrayList<>());
    private final List<ExecutorService> executors = Collections.synchronizedList(new ArrayList<>());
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
        if (limit <= 0) {
            throw new IllegalArgumentException("limit must be positive");
        }
        ExecutorService executor = Executors.newFixedThreadPool(limit, runnable -> {
            Thread thread = new Thread(runnable, "controlled-" + started.incrementAndGet());
            thread.setDaemon(true);
            threads.add(thread);
            return thread;
        });
        executors.add(executor);
        return executor;
    }

    public int liveThreads() {
        int live = 0;
        synchronized (threads) {
            for (Thread thread : threads) {
                if (thread.isAlive()) {
                    live++;
                }
            }
        }
        return live;
    }

    @Override
    public void close() {
        synchronized (executors) {
            for (ExecutorService executor : executors) {
                executor.shutdownNow();
            }
            executors.clear();
        }
        synchronized (threads) {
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
    }

    public static boolean awaitTermination(ExecutorService executor) throws InterruptedException {
        executor.shutdown();
        return executor.awaitTermination(2, TimeUnit.SECONDS);
    }
}
