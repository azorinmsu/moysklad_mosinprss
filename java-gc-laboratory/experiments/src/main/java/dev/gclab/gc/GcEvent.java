package dev.gclab.gc;

/**
 * A single GC log event. Times are nanoseconds from JVM uptime.
 * Young/old sizes stay null when the collector does not publish them.
 */
public record GcEvent(
        int gcId,
        GcEventKind kind,
        String name,
        long endUptimeNanos,
        long durationNanos,
        Long heapBeforeBytes,
        Long heapAfterBytes,
        Long heapCapacityBytes,
        Long youngBeforeBytes,
        Long youngAfterBytes,
        Long oldBeforeBytes,
        Long oldAfterBytes,
        Integer humongousRegionsAfter
) {
    public long startUptimeNanos() {
        return endUptimeNanos - durationNanos;
    }

    public boolean isPause() {
        return kind == GcEventKind.PAUSE;
    }

    public boolean isConcurrent() {
        return kind == GcEventKind.CONCURRENT;
    }
}
