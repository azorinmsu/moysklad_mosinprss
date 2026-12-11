package dev.gclab.gc;

public record SafepointEvent(
        String name,
        long endUptimeNanos,
        long timeSinceLastNanos,
        long reachingNanos,
        long cleanupNanos,
        long atSafepointNanos,
        long leavingNanos,
        long totalNanos
) {
    public boolean gcRelated() {
        String value = name == null ? "" : name.toLowerCase();
        return value.contains("gc")
                || value.startsWith("g1")
                || value.startsWith("zmark")
                || value.startsWith("zrelocate")
                || value.contains("shenandoah")
                || value.contains("gencollect")
                || value.contains("collect");
    }

    public long atSafepointStartNanos() {
        return endUptimeNanos - leavingNanos - atSafepointNanos;
    }

    public long atSafepointEndNanos() {
        return endUptimeNanos - leavingNanos;
    }
}
