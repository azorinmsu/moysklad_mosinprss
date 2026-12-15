package dev.gclab.app;

import dev.gclab.app.api.OrderRequest;
import dev.gclab.app.config.LabProperties;
import dev.gclab.app.service.CatalogService;
import dev.gclab.cache.BoundedProductCache;
import dev.gclab.data.EmulatedProductRepository;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogServiceTest {
    @Test
    void pricesAnOrderFromTheEmulatedCatalog() {
        EmulatedProductRepository repository = new EmulatedProductRepository(42, 32, 0);
        CatalogService service = new CatalogService(repository, new BoundedProductCache(repository, 20));
        var response = service.order(new OrderRequest("sku-1", 2));
        assertThat(response.quantity()).isEqualTo(2);
        assertThat(response.total().signum()).isPositive();
        assertThat(service.product(1).sku()).startsWith("SKU-");
    }

    @Test
    void propertiesKeepDefaults() {
        LabProperties properties = new LabProperties();
        assertThat(properties.getPayloadBytes()).isEqualTo(1024);
    }
}
