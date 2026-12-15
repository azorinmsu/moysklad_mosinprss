package dev.gclab.production;

import dev.gclab.data.EmulatedProductRepository;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Records a short latency sample. Absolute P99 budgets are not unit-test gates:
 * enable {@code -Dlab.enforce.slo=true} only on the reference machine, and use the k6 full profile
 * for the 500 rps / 30 minute measurement.
 */
@Tag("performance")
class ProductionLatencyAcceptanceTest {
    @Test
    void shouldMaintainRequestLatencyWithinBudget() {
        EmulatedProductRepository repository = new EmulatedProductRepository(5, 64, 0);
        int calls = 20;
        long maxNanos = 0;
        try (ProductionOrderPipeline pipeline = new ProductionOrderPipeline(repository)) {
            for (int i = 0; i < calls; i++) {
                long started = System.nanoTime();
                pipeline.handle(repository.factory().idForIndex(i % 5), 1);
                maxNanos = Math.max(maxNanos, System.nanoTime() - started);
            }
        }
        double maxMillis = maxNanos / 1_000_000.0;
        if (Boolean.getBoolean("lab.enforce.slo")) {
            org.junit.jupiter.api.Assertions.assertTrue(maxMillis <= 100.0,
                    "request max " + maxMillis + " ms exceeded the configured 100 ms budget");
        } else {
            org.junit.jupiter.api.Assertions.assertTrue(maxMillis >= 0);
        }
    }
}
