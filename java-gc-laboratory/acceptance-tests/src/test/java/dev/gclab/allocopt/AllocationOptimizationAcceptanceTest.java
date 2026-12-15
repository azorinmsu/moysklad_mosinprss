package dev.gclab.allocopt;

import dev.gclab.data.ProductFactory;
import dev.gclab.domain.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("acceptance")
class AllocationOptimizationAcceptanceTest {
    @TempDir
    Path tempDir;

    @Test
    void shouldProduceIdenticalString() {
        Order order = new ProductFactory(3, 0).order(4, 2);
        assertThat(new OptimizedOrderProcessor().process(order).label())
                .isEqualTo(new InefficientOrderProcessor().process(order).label());
    }

    @Test
    void shouldPreserveBusinessLogicAfterOptimization() {
        Order order = new ProductFactory(3, 0).order(4, 2);
        OrderView baseline = new InefficientOrderProcessor().process(order);
        OrderView optimized = new OptimizedOrderProcessor().process(order);
        assertThat(optimized.orderId()).isEqualTo(baseline.orderId());
        assertThat(optimized.indexes()).isEqualTo(baseline.indexes());
        assertThat(optimized.price()).isEqualByComparingTo(baseline.price());
    }

    @Test
    void shouldReduceAllocationsAfterOptimization() {
        Order order = new ProductFactory(3, 0).order(4, 2);
        InefficientOrderProcessor baseline = new InefficientOrderProcessor();
        OptimizedOrderProcessor optimized = new OptimizedOrderProcessor();
        for (int i = 0; i < 100; i++) {
            baseline.process(order);
            optimized.process(order);
        }
        long baselineBytes = AllocationMeter.measure(() -> {
            for (int i = 0; i < 150; i++) {
                baseline.process(order);
            }
        });
        long optimizedBytes = AllocationMeter.measure(() -> {
            for (int i = 0; i < 150; i++) {
                optimized.process(order);
            }
        });
        assertThat((double) optimizedBytes / baselineBytes)
                .isLessThanOrEqualTo(AllocationBudgets.MAX_OPTIMIZED_TO_BASELINE_RATIO);
    }

    @Test
    void shouldProcessFileWithoutLoadingEntireContent() throws Exception {
        Path file = tempDir.resolve("payload.bin");
        byte[] payload = new byte[512 * 1024];
        for (int i = 0; i < payload.length; i++) {
            payload[i] = (byte) (i * 31);
        }
        Files.write(file, payload);
        WholeFileProcessor whole = new WholeFileProcessor();
        StreamingFileProcessor streaming = new StreamingFileProcessor();
        assertThat(streaming.checksum(file)).isEqualTo(whole.checksum(file));
        assertThat(streaming.maxBufferBytes()).isLessThanOrEqualTo(8192);
        assertThat(streaming.maxBufferBytes()).isLessThan(whole.maxBufferBytes());
    }
}
