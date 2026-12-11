package dev.gclab.cache;

import dev.gclab.data.ProductFactory;
import dev.gclab.domain.LeakyProductMetadata;
import dev.gclab.domain.Product;
import dev.gclab.domain.ProductMetadata;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WeakHashMapBackReferenceLeakTest {
    @Test
    @Tag("reproduction")
    void shouldReproduceWeakHashMapLeakWhenValueReferencesKey() {
        Product product = new ProductFactory(4, 8).create(3);
        LeakyProductMetadata metadata = new LeakyProductMetadata(product);
        assertThat(metadata.retainsKey(product)).isTrue();
        assertThat(metadata.label()).isEqualTo(product.sku());
    }

    @Test
    void productMetadataExposesTheSkuLabel() {
        Product product = new ProductFactory(4, 8).create(8);
        ProductMetadata metadata = new ProductMetadata(product);
        assertThat(metadata.label()).isEqualTo(product.sku());
    }
}
