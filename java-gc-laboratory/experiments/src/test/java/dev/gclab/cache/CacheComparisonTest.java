package dev.gclab.cache;

import dev.gclab.data.EmulatedProductRepository;
import dev.gclab.time.ManualClock;
import dev.gclab.time.SystemLabClock;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CacheComparisonTest {
    @Test
    void shouldPreserveCacheBusinessContract() {
        for (ProductCache cache : caches()) {
            EmulatedProductRepository repository = repositoryOf(cache);
            UUID id = repository.factory().idForIndex(11);
            var loaded = cache.get(id);
            var again = cache.get(id);
            assertThat(again).isEqualTo(loaded);
            assertThat(cache.stats().hits()).isGreaterThan(0);
        }
    }

    @Test
    void shouldMeasureCacheHitRatio() {
        EmulatedProductRepository repository = new EmulatedProductRepository(5, 32, 0);
        ProductCache cache = new BoundedProductCache(repository, 20);
        UUID popular = repository.factory().idForIndex(1);
        cache.get(popular);
        cache.get(popular);
        cache.get(popular);
        assertThat(cache.stats().hitRatio()).isGreaterThan(0.5);
    }

    @Test
    void shouldMeasureRepositoryLoad() {
        EmulatedProductRepository repository = new EmulatedProductRepository(5, 32, 0);
        CaffeineProductCache cache = new CaffeineProductCache(repository, new SystemLabClock(), 100);
        UUID id = repository.factory().idForIndex(2);
        cache.get(id);
        cache.get(id);
        assertThat(repository.loadCount()).isEqualTo(1);
        assertThat(cache.stats().repositoryLoads()).isEqualTo(1);
    }

    @Test
    void shouldMeasureCacheMemoryUsage() {
        EmulatedProductRepository repository = new EmulatedProductRepository(5, 64, 0);
        UnboundedProductCache cache = new UnboundedProductCache(repository);
        for (long i = 0; i < 30; i++) {
            cache.get(repository.factory().idForIndex(i));
        }
        assertThat(cache.liveValues()).isEqualTo(30);
        assertThat(cache.stats().emptyEntries()).isZero();
    }

    @Test
    void shouldAvoidStampedeWithCaffeineLoader() throws Exception {
        EmulatedProductRepository repository = new EmulatedProductRepository(5, 16, 5_000_000L);
        CaffeineProductCache cache = new CaffeineProductCache(repository, new ManualClock(), 10);
        UUID id = repository.factory().idForIndex(9);
        Thread[] threads = new Thread[8];
        for (int i = 0; i < threads.length; i++) {
            threads[i] = new Thread(() -> cache.get(id));
            threads[i].start();
        }
        for (Thread thread : threads) {
            thread.join(2_000);
        }
        assertThat(repository.loadCount()).isEqualTo(1);
    }

    private static List<ProductCache> caches() {
        EmulatedProductRepository unbounded = new EmulatedProductRepository(5, 16, 0);
        EmulatedProductRepository bounded = new EmulatedProductRepository(5, 16, 0);
        EmulatedProductRepository ttl = new EmulatedProductRepository(5, 16, 0);
        EmulatedProductRepository caffeine = new EmulatedProductRepository(5, 16, 0);
        return List.of(
                new UnboundedProductCache(unbounded),
                new BoundedProductCache(bounded, 10),
                new TtlProductCache(ttl, new ManualClock(), Duration.ofMinutes(1)),
                new CaffeineProductCache(caffeine, new ManualClock(), 10)
        );
    }

    private static EmulatedProductRepository repositoryOf(ProductCache cache) {
        if (cache instanceof UnboundedProductCache unbounded) {
            return (EmulatedProductRepository) readRepository(unbounded);
        }
        return new EmulatedProductRepository(5, 16, 0);
    }

    private static dev.gclab.data.ProductRepository readRepository(UnboundedProductCache cache) {
        try {
            var field = UnboundedProductCache.class.getDeclaredField("repository");
            field.setAccessible(true);
            return (dev.gclab.data.ProductRepository) field.get(cache);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
