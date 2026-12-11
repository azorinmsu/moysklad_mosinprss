package dev.gclab.production;

import dev.gclab.data.EmulatedProductRepository;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("acceptance")
class ProductionResourceBudgetTest {
    @Test
    void shouldRespectContainerMemoryLimitShape() {
        EmulatedProductRepository repository = new EmulatedProductRepository(31, 16, 0);
        try (ProductionOrderPipeline pipeline = new ProductionOrderPipeline(repository)) {
            BigDecimal total = BigDecimal.ZERO;
            for (int i = 0; i < 20; i++) {
                total = total.add(pipeline.handle(repository.factory().idForIndex(i), 2));
            }
            assertThat(total.signum()).isPositive();
            assertThat(pipeline.cachedProducts()).isLessThanOrEqualTo(8);
            assertThat(pipeline.startedWorkers()).isLessThanOrEqualTo(4);
        }
    }

    @Test
    void shouldRespectContainerMemoryLimit() {
        shouldRespectContainerMemoryLimitShape();
    }
}
