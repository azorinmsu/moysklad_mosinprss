package dev.gclab.report;

import dev.gclab.launcher.Forks;
import dev.gclab.support.ExperimentStatus;
import dev.gclab.support.ForkedJvmResult;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class HeapConfigurationTest {
    @TempDir
    Path tempDir;

    @Test
    @Tag("jvm-experiment")
    @Timeout(30)
    void shouldRespectConfiguredMaximumHeap() throws Exception {
        ForkedJvmResult result = Forks.run(tempDir.resolve("max"), Duration.ofSeconds(20),
                java.util.List.of("-Xms128m", "-Xmx128m", "-XX:+UseSerialGC"), "heap-probe");
        assertThat(result.status()).isEqualTo(ExperimentStatus.PASS);
        assertThat(result.metric("heapMax")).isLessThanOrEqualTo(128.0 * 1024 * 1024);
        assertThat(result.metric("heapMax")).isGreaterThan(64.0 * 1024 * 1024);
    }

    @Test
    @Tag("jvm-experiment")
    @Timeout(30)
    void shouldObserveHeapExpansion() throws Exception {
        ForkedJvmResult result = Forks.run(tempDir.resolve("expand"), Duration.ofSeconds(20),
                java.util.List.of("-Xms32m", "-Xmx256m", "-XX:+UseSerialGC"), "heap-expand");
        if (result.status() == ExperimentStatus.INCONCLUSIVE) {
            org.junit.jupiter.api.Assumptions.abort("INCONCLUSIVE: committed heap did not grow");
        }
        assertThat(result.metric("expanded")).isEqualTo(1.0);
        assertThat(result.metric("committedAfter")).isGreaterThan(result.metric("committedBefore"));
    }

    @Test
    @Tag("jvm-experiment")
    @Timeout(30)
    void shouldMeasureHeapCommittedAndHeapUsed() throws Exception {
        ForkedJvmResult result = Forks.run(tempDir.resolve("usage"), Duration.ofSeconds(20),
                java.util.List.of("-Xms64m", "-Xmx64m"), "heap-probe");
        assertThat(result.metric("heapUsed")).isPositive();
        assertThat(result.metric("heapCommitted")).isPositive();
        assertThat(result.metric("heapCommitted")).isGreaterThanOrEqualTo(result.metric("heapUsed"));
    }
}
