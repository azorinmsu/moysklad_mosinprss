package dev.gclab.cache;

import dev.gclab.data.ProductRepository;
import dev.gclab.domain.Product;

import java.lang.ref.Reference;
import java.lang.ref.ReferenceQueue;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;

final class ReferenceCacheCore<R extends Reference<Product>> {
    @FunctionalInterface
    interface RefFactory<R extends Reference<Product>> {
        R create(UUID key, Product value, ReferenceQueue<Product> queue);
    }

    private final ConcurrentHashMap<UUID, R> entries;
    private final ReferenceQueue<Product> queue;
    private final ProductRepository repository;
    private final RefFactory<R> refFactory;
    private final Function<R, UUID> keyExtractor;
    private final ConcurrentHashMap<UUID, CompletableFuture<Product>> inFlight = new ConcurrentHashMap<>();
    private final AtomicLong hits = new AtomicLong();
    private final AtomicLong misses = new AtomicLong();
    private final AtomicLong clearedReferences = new AtomicLong();

    ReferenceCacheCore(
            ConcurrentHashMap<UUID, R> entries,
            ReferenceQueue<Product> queue,
            ProductRepository repository,
            RefFactory<R> refFactory,
            Function<R, UUID> keyExtractor) {
        this.entries = entries;
        this.queue = queue;
        this.repository = repository;
        this.refFactory = refFactory;
        this.keyExtractor = keyExtractor;
    }

    Product get(UUID id) {
        drainReferenceQueue();
        R ref = entries.get(id);
        Product value = ref == null ? null : ref.get();
        if (value != null) {
            hits.incrementAndGet();
            return value;
        }
        misses.incrementAndGet();
        return loadSingleFlight(id);
    }

    private Product loadSingleFlight(UUID id) {
        while (true) {
            CompletableFuture<Product> ours = new CompletableFuture<>();
            CompletableFuture<Product> existing = inFlight.putIfAbsent(id, ours);
            if (existing == null) {
                try {
                    R currentRef = entries.get(id);
                    Product current = currentRef == null ? null : currentRef.get();
                    if (current != null) {
                        ours.complete(current);
                        return current;
                    }
                    Product loaded = repository.findById(id);
                    R updated = entries.compute(id, (k, present) -> {
                        if (present != null && present.get() != null) {
                            return present;
                        }
                        return refFactory.create(id, loaded, queue);
                    });
                    Product result = updated.get();
                    Product finalValue = result != null ? result : loaded;
                    ours.complete(finalValue);
                    return finalValue;
                } catch (Throwable throwable) {
                    ours.completeExceptionally(throwable);
                    throw throwable;
                } finally {
                    inFlight.remove(id, ours);
                }
            }
            try {
                return existing.join();
            } catch (CompletionException exception) {
                if (exception.getCause() instanceof RuntimeException runtime) {
                    throw runtime;
                }
                throw exception;
            }
        }
    }

    void put(UUID id, Product product) {
        entries.put(id, refFactory.create(id, product, queue));
    }

    int size() {
        return entries.size();
    }

    long liveValues() {
        long live = 0;
        for (R ref : entries.values()) {
            if (ref.get() != null) {
                live++;
            }
        }
        return live;
    }

    long clearedReferences() {
        return clearedReferences.get();
    }

    @SuppressWarnings("unchecked")
    void drainReferenceQueue() {
        Reference<? extends Product> polled;
        while ((polled = queue.poll()) != null) {
            clearedReferences.incrementAndGet();
            R ref = (R) polled;
            entries.remove(keyExtractor.apply(ref), ref);
        }
    }

    CacheStats stats() {
        return new CacheStats(
                hits.get(),
                misses.get(),
                size(),
                liveValues(),
                clearedReferences.get(),
                repository.loadCount());
    }

    void clear() {
        entries.clear();
    }
}
