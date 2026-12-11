package dev.gclab.cache;

import java.lang.ref.ReferenceQueue;
import java.lang.ref.SoftReference;
import java.util.UUID;

public final class KeyedSoftReference<T> extends SoftReference<T> {
    private final UUID key;

    public KeyedSoftReference(UUID key, T value, ReferenceQueue<? super T> queue) {
        super(value, queue);
        this.key = key;
    }

    public UUID key() {
        return key;
    }
}
