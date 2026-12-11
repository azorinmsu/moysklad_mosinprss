package dev.gclab.nativemem;

/**
 * Student entry point for task 9. Allocate native memory and release it deterministically.
 */
public final class ManagedDirectMemory implements AutoCloseable {
    public void allocate(int bytes) {
        throw new UnsupportedOperationException(
                "TODO: выделите native-память так, чтобы её можно было освободить в close()");
    }

    public long retainedBytes() {
        throw new UnsupportedOperationException("TODO: сколько native-байтов ещё удерживается");
    }

    @Override
    public void close() {
        throw new UnsupportedOperationException("TODO: освободите native-память");
    }
}
