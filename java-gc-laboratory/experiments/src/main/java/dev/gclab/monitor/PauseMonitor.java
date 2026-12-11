package dev.gclab.monitor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.locks.LockSupport;

/**
 * Samples the gap between wakeups. A gap above the period is an execution delay.
 * The delay is not assumed to be a GC pause; correlate it with GC and safepoint logs.
 */
public final class PauseMonitor implements AutoCloseable {
    public interface Sleeper {
        void park(long nanos) throws InterruptedException;
    }

    private final long periodNanos;
    private final long thresholdNanos;
    private final Sleeper sleeper;
    private final List<PauseSample> samples = Collections.synchronizedList(new ArrayList<>());
    private volatile boolean running;
    private Thread thread;

    public PauseMonitor() {
        this(10_000_000L, 2_000_000L, nanos -> LockSupport.parkNanos(nanos));
    }

    public PauseMonitor(long periodNanos, long thresholdNanos, Sleeper sleeper) {
        this.periodNanos = periodNanos;
        this.thresholdNanos = thresholdNanos;
        this.sleeper = sleeper;
    }

    public void recordInterval(long expectedNanos, long actualNanos, long timestampNanos) {
        long delay = actualNanos - expectedNanos;
        if (delay > thresholdNanos) {
            samples.add(new PauseSample(timestampNanos, delay));
        }
    }

    public void start() {
        if (running) {
            return;
        }
        running = true;
        thread = new Thread(this::loop, "pause-monitor");
        thread.setDaemon(true);
        thread.start();
    }

    private void loop() {
        long last = System.nanoTime();
        while (running && !Thread.currentThread().isInterrupted()) {
            try {
                sleeper.park(periodNanos);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                break;
            }
            long now = System.nanoTime();
            recordInterval(periodNanos, now - last, now);
            last = now;
        }
    }

    public List<PauseSample> samples() {
        synchronized (samples) {
            return List.copyOf(samples);
        }
    }

    public PauseHistogram histogram() {
        List<PauseSample> copy = samples();
        if (copy.isEmpty()) {
            throw new IllegalStateException("no pause samples recorded");
        }
        return new PauseHistogram(copy);
    }

    public long periodNanos() {
        return periodNanos;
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
