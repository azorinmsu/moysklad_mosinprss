package dev.gclab.report;

import dev.gclab.allocopt.AllocationMeter;
import dev.gclab.data.ProductFactory;
import dev.gclab.support.ExperimentStatus;
import dev.gclab.support.ForkedJvmRequest;
import dev.gclab.support.ForkedJvmResult;
import dev.gclab.support.ForkedJvmRunner;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("acceptance")
class HeapOptimizationAcceptanceTest {
    @TempDir
    Path tempDir;

    @Test
    void shouldGenerateIdenticalReportAfterOptimization() {
        ProductFactory factory = new ProductFactory(7, 32);
        ReportSummary naive = new NaiveReportService(factory).generate(40);
        ReportSummary optimized = new OptimizedReportGenerator(factory).generate(40);
        assertThat(optimized).isEqualTo(naive);
    }

    @Test
    void shouldReduceReportMemoryConsumption() {
        ProductFactory factory = new ProductFactory(7, 64);
        NaiveReportService naive = new NaiveReportService(factory);
        OptimizedReportGenerator optimized = new OptimizedReportGenerator(factory);
        naive.generate(30);
        optimized.generate(30);
        long naiveBytes = AllocationMeter.measure(() -> naive.generate(80));
        long optimizedBytes = AllocationMeter.measure(() -> optimized.generate(80));
        assertThat(optimizedBytes).isLessThan((long) (naiveBytes * 0.70));
    }

    @Test
    @Timeout(40)
    void shouldProcessReportWithinConfiguredMemoryBudget() throws Exception {
        ForkedJvmResult result = new ForkedJvmRunner().run(new ForkedJvmRequest()
                .classpath(System.getProperty("java.class.path"))
                .mainClass("dev.gclab.launcher.ExperimentMain")
                .outputDirectory(tempDir)
                .timeout(Duration.ofSeconds(30))
                .gcLog(false)
                .jvmArgument("-Xmx64m")
                .jvmArgument("-Xms64m")
                .jvmArgument("-XX:+UseSerialGC")
                .applicationArgument("report-optimized")
                .applicationArgument("5000"));
        assertThat(result.status()).isEqualTo(ExperimentStatus.PASS);
        assertThat(result.metric("oom")).isEqualTo(0.0);
        assertThat(result.metric("orders")).isEqualTo(5000.0);
    }
}
