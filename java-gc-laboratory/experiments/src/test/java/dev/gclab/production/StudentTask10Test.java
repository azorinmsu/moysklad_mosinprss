package dev.gclab.production;

import dev.gclab.data.EmulatedProductRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class StudentTask10Test {
    @Test
    void shouldMaintainStableRetainedMemory() {
        EmulatedProductRepository repository = new EmulatedProductRepository(30, 32, 0);
        try (ProductionOrderPipeline pipeline = new ProductionOrderPipeline(repository)) {
            BigDecimal total = BigDecimal.ZERO;
            for (int i = 0; i < 30; i++)
                total = total.add(pipeline.handle(repository.factory().idForIndex(i % 15), 2));

            assertThat(total.signum()).isPositive();
            assertThat(pipeline.cachedProducts()).isLessThanOrEqualTo(8);
            assertThat(pipeline.retainedReportBuffers()).isLessThanOrEqualTo(8);
            assertThat(pipeline.startedWorkers()).isLessThanOrEqualTo(4);
            assertThat(pipeline.currentContext()).isNull();
        }
    }
}
