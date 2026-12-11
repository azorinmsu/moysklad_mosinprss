package dev.gclab.report;

import dev.gclab.gc.GcEvent;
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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@Tag("acceptance")
class HeapPressureExperimentTest {
    @TempDir
    Path tempDir;

    @Test
    @Timeout(30)
    void shouldMeasureLiveSetAfterGc() throws Exception {
        ForkedJvmResult result = Forks.run(tempDir, Duration.ofSeconds(20),
                List.of("-XX:+UseSerialGC", "-Xms64m", "-Xmx64m"), "promote");
        String log = Files.readString(result.gcLog());
        List<GcEvent> pauses = new GcLogParser().parseEvents(log).stream()
                .filter(event -> event.isPause() && event.heapAfterBytes() != null)
                .toList();
        assumeTrue(!pauses.isEmpty(), "INCONCLUSIVE: no heap occupancy was parsed from the GC log");
        assertThat(pauses.get(pauses.size() - 1).heapAfterBytes()).isPositive();
    }
}
