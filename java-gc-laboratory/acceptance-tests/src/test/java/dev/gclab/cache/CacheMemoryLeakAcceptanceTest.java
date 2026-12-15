package dev.gclab.cache;

import dev.gclab.data.EmulatedProductRepository;
import dev.gclab.domain.Product;
import dev.gclab.domain.ProductMetadata;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("acceptance")
class CacheMemoryLeakAcceptanceTest {
    @Test
    void shouldRemoveBackReferenceLeak() {
        Product product = new dev.gclab.data.ProductFactory(1, 4).create(1);
        ProductMetadata metadata = new ProductMetadata(product);
        assertThat(metadata.retainsKey(product)).isFalse();
        assertThat(metadata.label()).isEqualTo(product.sku());
    }

    @Test
    void shouldStabilizeRetainedMemoryAfterOptimization() {
        EmulatedProductRepository repository = new EmulatedProductRepository(14, 64, 0);
        BoundedProductCache cache = new BoundedProductCache(repository, 25);
        for (long i = 0; i < 200; i++) {
            cache.get(repository.factory().idForIndex(i));
        }
        int afterFirstWave = cache.size();
        for (long i = 200; i < 400; i++) {
            cache.get(repository.factory().idForIndex(i));
        }
        assertThat(cache.size()).isEqualTo(afterFirstWave);
        assertThat(cache.size()).isLessThanOrEqualTo(25);
    }
}
