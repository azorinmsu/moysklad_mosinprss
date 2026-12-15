package dev.gclab.time;

public final class SystemLabClock implements LabClock {
    @Override
    public long millis() {
        return System.currentTimeMillis();
    }
}
