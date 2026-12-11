package dev.gclab.monitor;

import java.lang.ref.Reference;
import java.lang.ref.ReferenceQueue;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Counts references enqueued by the garbage collector or by an explicit enqueue.
 * The thread is a daemon and is stopped by {@link #close()}.
 */
public final class ReferenceQueueMonitor implements AutoCloseable {
    private final ReferenceQueue<?> queue;
    private final AtomicLong enqueued = new AtomicLong();
    private volatile boolean running;
    private Thread thread;

    public ReferenceQueueMonitor(ReferenceQueue<?> queue) {
        this.queue = queue;
    }

    public void start() {
        if (running) {
            return;
        }
        running = true;
        thread = new Thread(this::loop, "reference-queue-monitor");
        thread.setDaemon(true);
        thread.start();
    }

    private void loop() {
        while (running && !Thread.currentThread().isInterrupted()) {
            try {
                Reference<?> reference = queue.remove(200);
                if (reference != null) {
                    enqueued.incrementAndGet();
                }
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    public long enqueuedCount() {
        return enqueued.get();
    }

    @Override
    public void close() {
        running = false;
        if (thread != null) {
            thread.interrupt();
            try {
                thread.join(1_000);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
