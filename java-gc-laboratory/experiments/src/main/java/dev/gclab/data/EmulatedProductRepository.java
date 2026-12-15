package dev.gclab.data;

import dev.gclab.domain.Product;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Repository emulator. Every call allocates a new Product and does not keep it.
 * An optional delay models a remote store without adding database noise.
 */
public final class EmulatedProductRepository implements ProductRepository {
    private final ProductFactory factory;
    private final long delayNanos;
    private final AtomicLong loads = new AtomicLong();

    public EmulatedProductRepository(long seed, int payloadBytes, long delayNanos) {
        this.factory = new ProductFactory(seed, payloadBytes);
        this.delayNanos = Math.max(0, delayNanos);
    }

    @Override
    public Product findById(UUID id) {
        loads.incrementAndGet();
        if (delayNanos > 0) {
            long end = System.nanoTime() + delayNanos;
            while (System.nanoTime() < end) {
                Thread.onSpinWait();
            }
        }
        return factory.create(id);
    }

    public ProductFactory factory() {
        return factory;
    }

    @Override
    public long loadCount() {
        return loads.get();
    }

    @Override
    public void resetLoadCount() {
        loads.set(0);
    }
}
