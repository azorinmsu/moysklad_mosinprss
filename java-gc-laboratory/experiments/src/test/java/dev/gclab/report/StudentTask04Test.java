package dev.gclab.report;

import dev.gclab.allocopt.AllocationMeter;
import dev.gclab.data.ProductFactory;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StudentTask04Test {
    @Test
    void shouldGenerateIdenticalReportAfterOptimization() {
        ProductFactory factory = new ProductFactory(7, 64);
        NaiveReportService naive = new NaiveReportService(factory);
        OptimizedReportGenerator optimized = new OptimizedReportGenerator(factory);

        assertThat(optimized.generate(0)).isEqualTo(naive.generate(0));
        assertThat(optimized.generate(50)).isEqualTo(naive.generate(50));

        naive.generate(20);
        optimized.generate(20);
        long naiveBytes = AllocationMeter.measure(() -> naive.generate(60));
        long optimizedBytes = AllocationMeter.measure(() -> optimized.generate(60));
        assertThat(optimizedBytes).isLessThan(naiveBytes);
    }
}
