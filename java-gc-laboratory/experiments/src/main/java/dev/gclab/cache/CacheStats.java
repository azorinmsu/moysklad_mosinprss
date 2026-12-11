package dev.gclab.cache;

public record CacheStats(
        long hits,
        long misses,
        int size,
        long liveValues,
        long clearedReferences,
        long repositoryLoads
) {
    public double hitRatio() {
        long total = hits + misses;
        if (total == 0) {
            return 0.0;
        }
        return hits / (double) total;
    }

    public long emptyEntries() {
        return Math.max(0, size - liveValues);
    }
}
