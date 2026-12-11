package dev.gclab.production;

import dev.gclab.data.EmulatedProductRepository;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("acceptance")
class ProductionMemoryStabilityTest {
    @Test
    void shouldMaintainStableRetainedMemory() {
        EmulatedProductRepository repository = new EmulatedProductRepository(30, 32, 0);
        try (ProductionOrderPipeline pipeline = new ProductionOrderPipeline(repository)) {
            for (int i = 0; i < 40; i++) {
                pipeline.handle(repository.factory().idForIndex(i % 10), 1);
            }
            assertThat(pipeline.cachedProducts()).isLessThanOrEqualTo(10);
            assertThat(pipeline.retainedReportBuffers()).isLessThanOrEqualTo(10);
            assertThat(pipeline.currentContext()).isNull();
        }
    }

    @Test
    void shouldMaintainBoundedThreadCount() {
        EmulatedProductRepository repository = new EmulatedProductRepository(30, 16, 0);
        try (ProductionOrderPipeline pipeline = new ProductionOrderPipeline(repository)) {
            for (int i = 0; i < 20; i++) {
                pipeline.handle(repository.factory().idForIndex(i), 1);
            }
            assertThat(pipeline.startedWorkers()).isLessThanOrEqualTo(4);
        }
    }
}
