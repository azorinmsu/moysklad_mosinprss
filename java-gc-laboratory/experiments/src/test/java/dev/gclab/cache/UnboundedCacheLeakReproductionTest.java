package dev.gclab.cache;

import dev.gclab.data.EmulatedProductRepository;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("reproduction")
class UnboundedCacheLeakReproductionTest {
    @Test
    void shouldReproduceUnboundedCacheGrowth() {
        EmulatedProductRepository repository = new EmulatedProductRepository(1, 128, 0);
        UnboundedProductCache cache = new UnboundedProductCache(repository);
        for (long i = 0; i < 1_000; i++) {
            cache.get(repository.factory().idForIndex(i));
        }
        assertThat(cache.size()).isEqualTo(1_000);
        assertThat(cache.liveValues()).isEqualTo(1_000);
        assertThat(repository.loadCount()).isEqualTo(1_000);
    }

    @Test
    void shouldRetainCachedProductsThroughStrongReferences() {
        EmulatedProductRepository repository = new EmulatedProductRepository(1, 32, 0);
        UnboundedProductCache cache = new UnboundedProductCache(repository);
        var id = repository.factory().idForIndex(4);
        var first = cache.get(id);
        var second = cache.get(id);
        assertThat(second).isSameAs(first);
        assertThat(cache.stats().hits()).isEqualTo(1);
        assertThat(cache.stats().hitRatio()).isEqualTo(0.5);
    }
}
