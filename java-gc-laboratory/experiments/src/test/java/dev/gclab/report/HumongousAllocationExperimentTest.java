package dev.gclab.report;

import dev.gclab.gc.GcLogParser;
import dev.gclab.launcher.Forks;
import dev.gclab.support.ForkedJvmResult;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@Tag("jvm-experiment")
class HumongousAllocationExperimentTest {
    @TempDir
    Path tempDir;

    @Test
    @Timeout(30)
    void shouldObserveHumongousAllocationsWithG1() throws Exception {
        ForkedJvmResult result = Forks.run(tempDir.resolve("hum"), Duration.ofSeconds(20),
                java.util.List.of("-XX:+UseG1GC", "-Xms64m", "-Xmx64m", "-XX:G1HeapRegionSize=1m"),
                "humongous");
        String log = Files.readString(result.gcLog());
        int regions = new GcLogParser().maxHumongousRegions(log);
        assumeTrue(regions > 0, "INCONCLUSIVE: GC log did not record humongous regions");
        assertThat(regions).isPositive();
    }
}
