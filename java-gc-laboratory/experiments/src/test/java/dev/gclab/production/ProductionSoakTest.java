package dev.gclab.production;

import dev.gclab.data.EmulatedProductRepository;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Short soak of the in-process pipeline. The 30 minute profile is the k6 soak scenario,
 * not this test.
 */
@Tag("performance")
class ProductionSoakTest {
    @Test
    void shouldSurviveExtendedLoadTest() {
        EmulatedProductRepository repository = new EmulatedProductRepository(8, 64, 0);
        int errors = 0;
        int calls = 0;
        long deadline = System.nanoTime() + 1_000_000_000L;
        try (ProductionOrderPipeline pipeline = new ProductionOrderPipeline(repository)) {
            while (System.nanoTime() < deadline) {
                try {
                    pipeline.handle(repository.factory().idForIndex(calls % 7), 1);
                } catch (RuntimeException exception) {
                    errors++;
                }
                calls++;
            }
        }
        assertThat(calls).isGreaterThan(0);
        assertThat(errors).isZero();
    }
}
