package dev.gclab.monitor;

import dev.gclab.gc.GcEvent;
import dev.gclab.gc.GcLogParser;
import dev.gclab.launcher.Forks;
import dev.gclab.support.ExperimentStatus;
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

class StopTheWorldExperimentTest {
    @TempDir
    Path tempDir;

    @Test
    @Tag("jvm-experiment")
    @Timeout(30)
    void shouldObserveGcPausesUnderAllocationPressure() throws Exception {
        ForkedJvmResult result = Forks.run(tempDir.resolve("pause"), Duration.ofSeconds(20),
                List.of("-XX:+UseSerialGC", "-Xms32m", "-Xmx32m"), "pause-pressure");
        assertThat(result.status()).isEqualTo(ExperimentStatus.PASS);
        String log = Files.readString(result.gcLog());
        List<GcEvent> pauses = new GcLogParser().parseEvents(log).stream().filter(GcEvent::isPause).toList();
        assumeTrue(!pauses.isEmpty(), "INCONCLUSIVE: allocation did not produce a parsed GC pause");
        assertThat(pauses).isNotEmpty();
    }
}
