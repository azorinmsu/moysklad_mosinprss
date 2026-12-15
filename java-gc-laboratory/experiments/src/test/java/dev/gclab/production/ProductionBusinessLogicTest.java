package dev.gclab.production;

import dev.gclab.data.EmulatedProductRepository;
import dev.gclab.data.ProductFactory;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ProductionBusinessLogicTest {
    @Test
    void shouldPreserveOrderProcessingBusinessLogic() {
        EmulatedProductRepository repository = new EmulatedProductRepository(21, 64, 0);
        ProductFactory factory = repository.factory();
        try (ProductionOrderPipeline pipeline = new ProductionOrderPipeline(repository)) {
            var id = factory.idForIndex(4);
            BigDecimal total = pipeline.handle(id, 3);
            assertThat(total).isEqualByComparingTo(factory.create(id).price().multiply(BigDecimal.valueOf(3)));
        }
    }

    @Test
    void shouldProcessOrdersWithoutErrors() {
        EmulatedProductRepository repository = new EmulatedProductRepository(21, 32, 0);
        try (ProductionOrderPipeline pipeline = new ProductionOrderPipeline(repository)) {
            for (int i = 0; i < 5; i++) {
                assertThat(pipeline.handle(repository.factory().idForIndex(i), 1).signum()).isPositive();
            }
        }
    }
}
