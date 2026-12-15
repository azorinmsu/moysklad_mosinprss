package dev.gclab.cache;

import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.util.UUID;

public final class KeyedWeakReference<T> extends WeakReference<T> {
    private final UUID key;

    public KeyedWeakReference(UUID key, T value, ReferenceQueue<? super T> queue) {
        super(value, queue);
        this.key = key;
    }

    public UUID key() {
        return key;
    }
}
