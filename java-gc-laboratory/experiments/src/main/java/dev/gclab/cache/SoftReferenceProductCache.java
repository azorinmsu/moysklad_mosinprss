package dev.gclab.cache;

import dev.gclab.data.ProductRepository;
import dev.gclab.domain.Product;

import java.lang.ref.ReferenceQueue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class SoftReferenceProductCache implements ProductCache {
    final ConcurrentHashMap<UUID, KeyedSoftReference<Product>> entries = new ConcurrentHashMap<>();
    final ReferenceQueue<Product> queue = new ReferenceQueue<>();
    final ProductRepository repository;
    private final ReferenceCacheCore<KeyedSoftReference<Product>> core;

    public SoftReferenceProductCache(ProductRepository repository) {
        this.repository = repository;
        this.core = new ReferenceCacheCore<>(
                entries, queue, repository, KeyedSoftReference::new, KeyedSoftReference::key);
    }

    @Override
    public Product get(UUID id) {
        return core.get(id);
    }

    @Override
    public void put(UUID id, Product product) {
        core.put(id, product);
    }

    @Override
    public int size() {
        return core.size();
    }

    @Override
    public long liveValues() {
        return core.liveValues();
    }

    public long clearedReferences() {
        return core.clearedReferences();
    }

    public void drainReferenceQueue() {
        core.drainReferenceQueue();
    }

    @Override
    public CacheStats stats() {
        return core.stats();
    }

    @Override
    public void clear() {
        core.clear();
    }
}
