package dev.gclab.nativemem;

import sun.misc.Unsafe;

import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

public final class ManagedDirectMemory implements AutoCloseable {
    private static final Unsafe UNSAFE = resolveUnsafe();
    private final List<ByteBuffer> buffers = new ArrayList<>();
    private long retainedBytes;

    public synchronized void allocate(int bytes) {
        if (bytes <= 0) {
            throw new IllegalArgumentException("bytes must be positive");
        }
        ByteBuffer buffer = ByteBuffer.allocateDirect(bytes);
        buffer.put(0, (byte) 1);
        buffers.add(buffer);
        retainedBytes += bytes;
    }

    public synchronized long retainedBytes() {
        return retainedBytes;
    }

    @Override
    public synchronized void close() {
        for (ByteBuffer buffer : buffers) {
            UNSAFE.invokeCleaner(buffer);
        }
        buffers.clear();
        retainedBytes = 0;
    }

    private static Unsafe resolveUnsafe() {
        try {
            Field field = Unsafe.class.getDeclaredField("theUnsafe");
            field.setAccessible(true);
            return (Unsafe) field.get(null);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Unable to access Unsafe for direct buffer cleanup", exception);
        }
    }
}
