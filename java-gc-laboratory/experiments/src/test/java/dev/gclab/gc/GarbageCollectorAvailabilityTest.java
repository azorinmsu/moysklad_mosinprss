package dev.gclab.gc;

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
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@Tag("jvm-experiment")
class GarbageCollectorAvailabilityTest {
    @TempDir
    Path tempDir;

    @Test
    @Timeout(20)
    void shouldDetectSupportedGarbageCollectors() throws Exception {
        ForkedJvmResult result = probe("default", java.util.List.of("-XX:+UseG1GC"));
        assertThat(result.status()).isEqualTo(ExperimentStatus.PASS);
        assertThat(result.metricText("collectors")).contains("G1");
    }

    @Test
    @Timeout(20)
    void shouldStartJvmWithSerialGc() throws Exception {
        assertCollector("serial");
    }

    @Test
    @Timeout(20)
    void shouldStartJvmWithParallelGc() throws Exception {
        assertCollector("parallel");
    }

    @Test
    @Timeout(20)
    void shouldStartJvmWithG1Gc() throws Exception {
        assertCollector("g1");
    }

    @Test
    @Timeout(30)
    void shouldStartJvmWithZgc() throws Exception {
        assertCollector("zgc");
    }

    @Test
    @Timeout(30)
    void shouldStartJvmWithGenerationalZgc() throws Exception {
        assertCollector("zgc-generational");
    }

    @Test
    @Timeout(30)
    void shouldStartJvmWithShenandoahGc() throws Exception {
        ForkedJvmResult result = probe("shenandoah", CollectorCatalog.byId("shenandoah").orElseThrow().jvmArguments());
        assumeTrue(result.status() != ExperimentStatus.UNSUPPORTED, "UNSUPPORTED: Shenandoah is not in this JDK");
        assertThat(result.status()).isEqualTo(ExperimentStatus.PASS);
        assertThat(result.metricText("collectors")).contains("Shenandoah");
    }

    private void assertCollector(String id) throws Exception {
        CollectorCatalog collector = CollectorCatalog.byId(id).orElseThrow();
        ForkedJvmResult result = probe(id, collector.jvmArguments());
        assumeTrue(result.status() != ExperimentStatus.UNSUPPORTED, "UNSUPPORTED: " + id);
        assertThat(result.exitCode()).isZero();
        for (String marker : collector.beanNameMarkers()) {
            assertThat(result.metricText("collectors")).contains(marker);
        }
    }

    private ForkedJvmResult probe(String name, java.util.List<String> arguments) throws Exception {
        return Forks.run(tempDir.resolve(name), Duration.ofSeconds(20), arguments, "gc-probe");
    }
}
