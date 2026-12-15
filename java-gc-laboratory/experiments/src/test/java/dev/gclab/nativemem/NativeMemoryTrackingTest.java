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

@Tag("jvm-experiment")
class NativeMemoryTrackingTest {
    @TempDir
    Path tempDir;

    @Test
    @Timeout(30)
    void shouldCollectNativeMemoryBaseline() throws Exception {
        ForkedJvmResult result = track();
        assertThat(result.status()).isEqualTo(ExperimentStatus.PASS);
        assertThat(result.metric("baselineTaken")).isEqualTo(1.0);
    }

    @Test
    @Timeout(30)
    void shouldCollectNativeMemoryDiff() throws Exception {
        ForkedJvmResult result = track();
        assertThat(result.metric("diffPresent")).isEqualTo(1.0);
    }

    private ForkedJvmResult track() throws Exception {
        return Forks.run(tempDir.resolve("nmt"), Duration.ofSeconds(20),
                List.of("-XX:NativeMemoryTracking=summary", "-Xmx64m"), "nmt");
    }
}
