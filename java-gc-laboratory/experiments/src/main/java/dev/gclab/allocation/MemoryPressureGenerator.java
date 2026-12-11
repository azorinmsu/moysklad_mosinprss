package dev.gclab.allocation;

import java.util.ArrayList;
import java.util.List;

/**
 * Allocates garbage until a caller-defined condition holds or a budget is exhausted.
 * The generator keeps only the objects the caller asked to retain.
 */
public final class MemoryPressureGenerator {
    public record PressureResult(long allocatedBytes, int retainedChunks, boolean budgetExhausted) {
    }

    public PressureResult allocateUntil(long maxBytes, int chunkBytes, boolean retain) {
        List<byte[]> retained = retain ? new ArrayList<>() : null;
        long allocated = 0;
        boolean exhausted = false;
        while (allocated < maxBytes) {
            int size = (int) Math.min(chunkBytes, maxBytes - allocated);
            if (size <= 0) {
                break;
            }
            try {
                byte[] chunk = new byte[size];
                chunk[0] = 1;
                if (retained != null) {
                    retained.add(chunk);
                }
                allocated += size;
            } catch (OutOfMemoryError error) {
                exhausted = true;
                break;
            }
        }
        return new PressureResult(allocated, retained == null ? 0 : retained.size(), exhausted);
    }

    public long allocateGarbage(long bytes, int chunkBytes) {
        return allocateUntil(bytes, chunkBytes, false).allocatedBytes();
    }
}
