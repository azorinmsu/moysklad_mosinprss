package dev.gclab.allocopt;

import dev.gclab.data.ProductFactory;
import dev.gclab.domain.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class StudentTask05Test {
    @TempDir
    Path tempDir;

    @Test
    void shouldPreserveBusinessLogicAfterOptimization() throws Exception {
        Order order = new ProductFactory(11, 0).order(3, 4);
        OrderView baseline = new InefficientOrderProcessor().process(order);
        OrderView optimized = new OptimizedOrderProcessor().process(order);

        assertThat(optimized.orderId()).isEqualTo(baseline.orderId());
        assertThat(optimized.label()).isEqualTo(baseline.label());
        assertThat(optimized.indexes()).isEqualTo(baseline.indexes());
        assertThat(optimized.price()).isEqualByComparingTo(baseline.price());

        Path file = tempDir.resolve("sample.bin");
        byte[] payload = new byte[64 * 1024];
        for (int i = 0; i < payload.length; i++) {
            payload[i] = (byte) (i * 17);
        }
        Files.write(file, payload);

        WholeFileProcessor whole = new WholeFileProcessor();
        StreamingFileProcessor streaming = new StreamingFileProcessor();
        assertThat(streaming.checksum(file)).isEqualTo(whole.checksum(file));
        assertThat(streaming.maxBufferBytes()).isLessThanOrEqualTo(8192);
    }
}
