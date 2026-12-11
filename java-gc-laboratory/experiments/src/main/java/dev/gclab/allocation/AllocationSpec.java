package dev.gclab.allocation;

public record AllocationSpec(
        Lifetime lifetime,
        int objectBytes,
        int objectCount,
        int mediumCycles,
        int longCycles,
        int shortRingSize
) {
    public AllocationSpec {
        if (objectBytes < 0 || objectCount < 0) {
            throw new IllegalArgumentException("sizes must be non-negative");
        }
        if (shortRingSize <= 0) {
            shortRingSize = 8;
        }
    }

    public static AllocationSpec of(Lifetime lifetime, int objectBytes, int objectCount) {
        return new AllocationSpec(lifetime, objectBytes, objectCount, 20, 200, 8);
    }
}
