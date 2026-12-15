package dev.gclab.context;

import java.util.ArrayList;
import java.util.List;

/**
 * Each request creates a new ThreadLocal and then drops the only strong reference to the key.
 * The value remains in the worker's ThreadLocalMap until the stale entry is expunged.
 * The list below deliberately does not retain the ThreadLocal instances.
 */
public final class DynamicThreadLocalContext {
    private final int payloadBytes;
    private final List<Integer> created = new ArrayList<>();

    public DynamicThreadLocalContext(int payloadBytes) {
        this.payloadBytes = payloadBytes;
    }

    public void handle(String orderId) {
        ThreadLocal<byte[]> local = new ThreadLocal<>();
        byte[] payload = new byte[payloadBytes];
        payload[0] = (byte) orderId.length();
        local.set(payload);
        created.add(payload.length);
        // The ThreadLocal key is not stored. The value stays reachable from the current thread.
    }

    public int requestedPayloads() {
        return created.size();
    }
}
