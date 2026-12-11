package dev.gclab.allocation;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Allocates objects with an explicit lifetime. Pinned objects stay reachable
 * from this generator until {@link #releasePinned()} is called.
 */
public final class AllocationGenerator {
    private final Deque<byte[]> shortLived = new ArrayDeque<>();
    private final List<byte[]> mediumLived = new ArrayList<>();
    private final List<byte[]> longLived = new ArrayList<>();
    private final List<byte[]> pinned = new ArrayList<>();
    private int mediumTicks;
    private int longTicks;
    private long allocatedObjects;
    private long allocatedBytes;

    public long allocate(AllocationSpec spec) {
        long before = allocatedObjects;
        for (int i = 0; i < spec.objectCount(); i++) {
            byte[] object = new byte[spec.objectBytes()];
            if (spec.objectBytes() > 0) {
                object[0] = (byte) i;
            }
            retain(spec, object);
            allocatedObjects++;
            allocatedBytes += spec.objectBytes();
        }
        return allocatedObjects - before;
    }

    private void retain(AllocationSpec spec, byte[] object) {
        switch (spec.lifetime()) {
            case TEMPORARY -> {
                // The local variable dies when the loop iteration ends.
            }
            case SHORT -> {
                shortLived.addLast(object);
                while (shortLived.size() > spec.shortRingSize()) {
                    shortLived.removeFirst();
                }
            }
            case MEDIUM -> {
                mediumLived.add(object);
                mediumTicks++;
                if (mediumTicks >= spec.mediumCycles()) {
                    mediumLived.clear();
                    mediumTicks = 0;
                }
            }
            case LONG -> {
                longLived.add(object);
                longTicks++;
                if (longTicks >= spec.longCycles()) {
                    longLived.clear();
                    longTicks = 0;
                }
            }
            case PINNED -> pinned.add(object);
        }
    }

    public int pinnedCount() {
        return pinned.size();
    }

    public int shortCount() {
        return shortLived.size();
    }

    public int mediumCount() {
        return mediumLived.size();
    }

    public int longCount() {
        return longLived.size();
    }

    public long allocatedObjects() {
        return allocatedObjects;
    }

    public long allocatedBytes() {
        return allocatedBytes;
    }

    public void releasePinned() {
        pinned.clear();
    }

    public void releaseAll() {
        shortLived.clear();
        mediumLived.clear();
        longLived.clear();
        pinned.clear();
    }
}
