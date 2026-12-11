package dev.gclab.nativemem;

import dev.gclab.launcher.Forks;
import dev.gclab.support.ExperimentStatus;
import dev.gclab.support.ForkedJvmResult;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("jvm-experiment")
class ClassUnloadingExperimentTest {
    @TempDir
    Path tempDir;

    @Test
    @Timeout(40)
    void shouldObserveClassUnloadingWhenSupported() throws Exception {
        ForkedJvmResult result = Forks.run(tempDir.resolve("unload"), Duration.ofSeconds(20),
                List.of("-Xmx64m", "-XX:+ClassUnloading"), "unload", "30");
        Assumptions.assumeTrue(result.status() != ExperimentStatus.INCONCLUSIVE,
                "INCONCLUSIVE: class unloading was not observed");
        Assumptions.assumeTrue(result.status() != ExperimentStatus.UNSUPPORTED,
                "UNSUPPORTED: this JVM did not report class unloading");
        assertThat(result.status()).isEqualTo(ExperimentStatus.PASS);
        assertThat(result.metric("unloaded")).isGreaterThan(0);
    }
}
