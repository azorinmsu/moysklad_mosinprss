package dev.gclab.cache;

import dev.gclab.data.ProductRepository;
import dev.gclab.domain.Product;
import dev.gclab.time.LabClock;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class TtlProductCache implements ProductCache {
    private record Entry(Product product, long expiresAtMillis) {
    }

    private final ProductRepository repository;
    private final LabClock clock;
    private final long ttlMillis;
    private final ConcurrentHashMap<UUID, Entry> entries = new ConcurrentHashMap<>();
    private final AtomicLong hits = new AtomicLong();
    private final AtomicLong misses = new AtomicLong();

    public TtlProductCache(ProductRepository repository, LabClock clock, Duration ttl) {
        this.repository = repository;
        this.clock = clock;
        this.ttlMillis = ttl.toMillis();
    }

    @Override
    public Product get(UUID id) {
        long now = clock.millis();
        Entry current = entries.get(id);
        if (current != null && current.expiresAtMillis() > now) {
            hits.incrementAndGet();
            return current.product();
        }
        misses.incrementAndGet();
        Product loaded = repository.findById(id);
        entries.put(id, new Entry(loaded, now + ttlMillis));
        return loaded;
    }

    @Override
    public void put(UUID id, Product product) {
        entries.put(id, new Entry(product, clock.millis() + ttlMillis));
    }

    @Override
    public int size() {
        return entries.size();
    }

    @Override
    public long liveValues() {
        long now = clock.millis();
        return entries.values().stream().filter(entry -> entry.expiresAtMillis() > now).count();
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
