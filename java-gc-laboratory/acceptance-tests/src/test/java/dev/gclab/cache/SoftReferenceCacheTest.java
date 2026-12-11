package dev.gclab.cache;

import dev.gclab.data.EmulatedProductRepository;
import dev.gclab.domain.Product;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("acceptance")
class SoftReferenceCacheTest {
    @Test
    void shouldReloadProductWhenSoftReferenceIsCleared() {
        EmulatedProductRepository repository = new EmulatedProductRepository(8, 32, 0);
        SoftReferenceProductCache cache = new SoftReferenceProductCache(repository);
        UUID id = repository.factory().idForIndex(1);
        Product first = cache.get(id);
        KeyedSoftReference<Product> reference = cache.entries.get(id);
        reference.clear();
        assertThat(reference.enqueue()).isTrue();
        Product reloaded = cache.get(id);
        assertThat(reloaded).isEqualTo(first);
        assertThat(reloaded).isNotSameAs(first);
        assertThat(repository.loadCount()).isEqualTo(2);
    }

    @Test
    void shouldNotRemoveNewValueWhenOldReferenceIsEnqueued() {
        EmulatedProductRepository repository = new EmulatedProductRepository(8, 16, 0);
        SoftReferenceProductCache cache = new SoftReferenceProductCache(repository);
        UUID id = repository.factory().idForIndex(2);
        cache.get(id);
        KeyedSoftReference<Product> old = cache.entries.get(id);
        old.clear();
        old.enqueue();
        Product fresh = repository.factory().create(id);
        cache.put(id, fresh);
        cache.drainReferenceQueue();
        assertThat(cache.entries.get(id).get()).isSameAs(fresh);
    }

    @Test
    void shouldHandleConcurrentCacheCleanup() throws Exception {
        EmulatedProductRepository repository = new EmulatedProductRepository(8, 16, 0);
        SoftReferenceProductCache cache = new SoftReferenceProductCache(repository);
        UUID id = repository.factory().idForIndex(3);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            executor.submit(task(ready, start, failure, () -> cache.get(id)));
            executor.submit(task(ready, start, failure, () -> cache.put(id, repository.factory().create(id))));
            ready.await();
            start.countDown();
        } finally {
            executor.shutdownNow();
        }
        assertThat(failure.get()).isNull();
        assertThat(cache.get(id)).isNotNull();
    }

    private static Runnable task(CountDownLatch ready, CountDownLatch start, AtomicReference<Throwable> failure, Runnable body) {
        return () -> {
            ready.countDown();
            try {
                start.await();
                body.run();
            } catch (Throwable throwable) {
                failure.set(throwable);
            }
        };
    }
}
