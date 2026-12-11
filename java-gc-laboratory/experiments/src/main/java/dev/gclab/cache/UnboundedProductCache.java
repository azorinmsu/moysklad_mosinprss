package dev.gclab.cache;

import dev.gclab.data.ProductRepository;
import dev.gclab.domain.Product;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** Strong cache without a capacity limit. Entries live as long as the map does. */
public final class UnboundedProductCache implements ProductCache {
    private final ProductRepository repository;
    private final ConcurrentHashMap<UUID, Product> entries = new ConcurrentHashMap<>();
    private final AtomicLong hits = new AtomicLong();
    private final AtomicLong misses = new AtomicLong();

    public UnboundedProductCache(ProductRepository repository) {
        this.repository = repository;
    }

    @Override
    public Product get(UUID id) {
        Product cached = entries.get(id);
        if (cached != null) {
            hits.incrementAndGet();
            return cached;
        }
        misses.incrementAndGet();
        Product loaded = repository.findById(id);
        Product previous = entries.putIfAbsent(id, loaded);
        return previous == null ? loaded : previous;
    }

    @Override
    public void put(UUID id, Product product) {
        entries.put(id, product);
    }

    @Override
    public int size() {
        return entries.size();
    }

    @Override
    public long liveValues() {
        return entries.size();
    }

    @Override
    public CacheStats stats() {
        return new CacheStats(hits.get(), misses.get(), size(), liveValues(), 0, repository.loadCount());
    }

    @Override
    public void clear() {
        entries.clear();
    }
}
