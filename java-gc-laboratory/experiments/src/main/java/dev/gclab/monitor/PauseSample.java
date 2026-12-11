package dev.gclab.monitor;

public record PauseSample(long timestampNanos, long delayNanos, DelayCause cause) {
    public PauseSample(long timestampNanos, long delayNanos) {
        this(timestampNanos, delayNanos, DelayCause.UNKNOWN);
    }

    public double delayMillis() {
        return delayNanos / 1_000_000.0;
    }
}
