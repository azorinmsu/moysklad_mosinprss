package dev.gclab.nativemem;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

/** Retains every allocated direct buffer. Heap objects stay small; native memory does not. */
public final class DirectBufferHolder {
    private final List<ByteBuffer> buffers = new ArrayList<>();

    public void allocate(int count, int bytes) {
        for (int i = 0; i < count; i++) {
            ByteBuffer buffer = ByteBuffer.allocateDirect(bytes);
            buffer.put((byte) 1);
            buffers.add(buffer);
        }
    }

    public int retainedBuffers() {
        return buffers.size();
    }

    public void releaseAll() {
        // Baseline keeps the buffers reachable.
    }
}
