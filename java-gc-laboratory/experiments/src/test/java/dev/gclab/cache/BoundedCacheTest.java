package dev.gclab.cache;

import dev.gclab.data.EmulatedProductRepository;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BoundedCacheTest {
    @Test
    void shouldNotExceedConfiguredCacheCapacity() {
        EmulatedProductRepository repository = new EmulatedProductRepository(2, 16, 0);
        BoundedProductCache cache = new BoundedProductCache(repository, 10);
        for (long i = 0; i < 50; i++) {
            cache.get(repository.factory().idForIndex(i));
        }
        assertThat(cache.size()).isLessThanOrEqualTo(10);
        assertThat(cache.liveValues()).isLessThanOrEqualTo(10);
    }
}
