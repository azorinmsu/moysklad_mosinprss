package dev.gclab.allocopt;

import dev.gclab.data.ProductFactory;
import dev.gclab.domain.Order;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AllocationHotspotExperimentTest {
    @Test
    void shouldIdentifyAllocationHotspots() {
        Order order = new ProductFactory(3, 0).order(1, 2);
        InefficientOrderProcessor processor = new InefficientOrderProcessor();
        for (int i = 0; i < 200; i++) {
            processor.process(order);
        }
        long bytes = AllocationMeter.measure(() -> {
            for (int i = 0; i < 200; i++) {
                processor.process(order);
            }
        });
        assertThat(bytes).isGreaterThan(50_000);
    }

    @Test
    void shouldMeasureAllocatedBytesPerOperation() {
        Order order = new ProductFactory(3, 0).order(1, 2);
        InefficientOrderProcessor processor = new InefficientOrderProcessor();
        processor.process(order);
        long bytes = AllocationMeter.measure(() -> processor.process(order));
        assertThat(bytes).isPositive();
    }
}
