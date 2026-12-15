package dev.gclab.time;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

public final class ManualClock implements LabClock {
    private final AtomicLong millis = new AtomicLong();

    public ManualClock() {
    }

    public ManualClock(long initialMillis) {
        this.millis.set(initialMillis);
    }

    @Override
    public long millis() {
        return millis.get();
    }

    public void advance(Duration duration) {
        millis.addAndGet(duration.toMillis());
    }
}
