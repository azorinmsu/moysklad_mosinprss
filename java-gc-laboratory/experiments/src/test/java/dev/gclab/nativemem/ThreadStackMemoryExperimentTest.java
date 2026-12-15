package dev.gclab.nativemem;

import dev.gclab.launcher.Forks;
import dev.gclab.support.ExperimentStatus;
import dev.gclab.support.ForkedJvmResult;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@Tag("jvm-experiment")
class ThreadStackMemoryExperimentTest {
    @TempDir
    Path tempDir;

    @Test
    @Timeout(40)
    void shouldMeasureReservedAndCommittedThreadStackMemory() throws Exception {
        ForkedJvmResult result = Forks.run(tempDir.resolve("platform"), Duration.ofSeconds(25),
                List.of("-Xss512k", "-Xmx64m"), "threads", "platform", "40");
        assumeTrue(result.status() != ExperimentStatus.UNSUPPORTED, "UNSUPPORTED");
        assertThat(result.metric("threads")).isEqualTo(40.0);
        assertThat(result.metric("rssDeltaKb")).isNotNull();
    }
}
