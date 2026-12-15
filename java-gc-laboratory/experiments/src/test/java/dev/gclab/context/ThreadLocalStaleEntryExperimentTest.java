package dev.gclab.context;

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
class ThreadLocalStaleEntryExperimentTest {
    @TempDir
    Path tempDir;

    @Test
    @Timeout(30)
    void shouldObserveStaleThreadLocalEntries() throws Exception {
        ForkedJvmResult result = Forks.run(tempDir, Duration.ofSeconds(20),
                List.of("--add-opens", "java.base/java.lang=ALL-UNNAMED", "-Xmx64m"),
                "threadlocal-stale");
        assumeTrue(result.status() != ExperimentStatus.UNSUPPORTED, "UNSUPPORTED");
        assumeTrue(result.status() != ExperimentStatus.INCONCLUSIVE, "INCONCLUSIVE");
        assertThat(result.status()).isEqualTo(ExperimentStatus.PASS);
        assertThat(result.metric("after")).isGreaterThan(result.metric("before"));
    }
}
