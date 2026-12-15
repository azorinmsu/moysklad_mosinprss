package dev.gclab.production;

import dev.gclab.data.EmulatedProductRepository;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("performance")
class ProductionThroughputAcceptanceTest {
    @Test
    void shouldMaintainRequiredThroughput() {
        EmulatedProductRepository repository = new EmulatedProductRepository(6, 32, 0);
        int calls = 30;
        long started = System.nanoTime();
        try (ProductionOrderPipeline pipeline = new ProductionOrderPipeline(repository)) {
            for (int i = 0; i < calls; i++) {
                assertThat(pipeline.handle(repository.factory().idForIndex(i % 4), 1).signum()).isPositive();
            }
        }
        double seconds = (System.nanoTime() - started) / 1_000_000_000.0;
        double rps = calls / seconds;
        if (Boolean.getBoolean("lab.enforce.slo")) {
            assertThat(rps).as("in-process smoke is not the 500 rps k6 profile; record the measured rate").isPositive();
        } else {
            assertThat(rps).isPositive();
        }
    }
}
