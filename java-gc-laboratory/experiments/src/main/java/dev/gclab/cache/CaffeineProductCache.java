package dev.gclab.cache;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Ticker;
import dev.gclab.data.ProductRepository;
import dev.gclab.domain.Product;
import dev.gclab.time.LabClock;

import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

public final class CaffeineProductCache implements ProductCache {
    private final ProductRepository repository;
    private final com.github.benmanes.caffeine.cache.Cache<UUID, Product> cache;
    private final AtomicLong hits = new AtomicLong();
    private final AtomicLong misses = new AtomicLong();

    public CaffeineProductCache(ProductRepository repository, LabClock clock, long maximumSize) {
        this.repository = repository;
        Ticker ticker = () -> TimeUnit.MILLISECONDS.toNanos(clock.millis());
        this.cache = Caffeine.newBuilder()
                .maximumSize(maximumSize)
                .ticker(ticker)
                .build();
    }

    @Override
    public Product get(UUID id) {
        Product cached = cache.getIfPresent(id);
        if (cached != null) {
            hits.incrementAndGet();
            return cached;
        }
        misses.incrementAndGet();
        return cache.get(id, key -> repository.findById(key));
    }

    @Override
    public void put(UUID id, Product product) {
        cache.put(id, product);
    }

    @Override
    public int size() {
        cache.cleanUp();
        return cache.asMap().size();
    }

    @Override
    public long liveValues() {
        return size();
    }

    @Override
    public CacheStats stats() {
        return new CacheStats(hits.get(), misses.get(), size(), liveValues(), 0, repository.loadCount());
    }

    @Override
    public void clear() {
        cache.invalidateAll();
    }
}
