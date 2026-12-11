package dev.gclab.cache;

import dev.gclab.data.ProductRepository;
import dev.gclab.domain.Product;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

public final class BoundedProductCache implements ProductCache {
    private final ProductRepository repository;
    private final int capacity;
    private final LinkedHashMap<UUID, Product> entries;
    private final AtomicLong hits = new AtomicLong();
    private final AtomicLong misses = new AtomicLong();

    public BoundedProductCache(ProductRepository repository, int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive");
        }
        this.repository = repository;
        this.capacity = capacity;
        this.entries = new LinkedHashMap<>(capacity, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<UUID, Product> eldest) {
                return size() > BoundedProductCache.this.capacity;
            }
        };
    }

    @Override
    public synchronized Product get(UUID id) {
        Product cached = entries.get(id);
        if (cached != null) {
            hits.incrementAndGet();
            return cached;
        }
        misses.incrementAndGet();
        Product loaded = repository.findById(id);
        entries.put(id, loaded);
        return loaded;
    }

    @Override
    public synchronized void put(UUID id, Product product) {
        entries.put(id, product);
    }

    @Override
    public synchronized int size() {
        return entries.size();
    }

    @Override
    public synchronized long liveValues() {
        return entries.size();
    }

    @Override
    public synchronized CacheStats stats() {
        return new CacheStats(hits.get(), misses.get(), size(), liveValues(), 0, repository.loadCount());
    }

    @Override
    public synchronized void clear() {
        entries.clear();
    }
}
