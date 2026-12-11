package dev.gclab.production;

import dev.gclab.data.EmulatedProductRepository;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("reproduction")
class ProductionWorkloadReproductionTest {
    @Test
    void shouldReproduceProductionPerformanceProblems() {
        EmulatedProductRepository repository = new EmulatedProductRepository(21, 32, 0);
        try (ProductionOrderPipeline pipeline = new ProductionOrderPipeline(repository)) {
            for (int i = 0; i < 15; i++) {
                pipeline.handle(repository.factory().idForIndex(i), 1);
            }
            assertThat(pipeline.cachedProducts()).isEqualTo(15);
            assertThat(pipeline.retainedReportBuffers()).isEqualTo(15);
            assertThat(pipeline.startedWorkers()).isEqualTo(15);
            assertThat(pipeline.currentContext()).isNotNull();
        }
    }
}
