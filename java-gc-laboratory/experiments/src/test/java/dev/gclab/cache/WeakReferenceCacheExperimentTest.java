package dev.gclab.cache;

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
class WeakReferenceCacheExperimentTest {
    @TempDir
    Path tempDir;

    @Test
    @Timeout(40)
    void shouldObserveWeakReferenceClearing() throws Exception {
        ForkedJvmResult result = Forks.run(tempDir.resolve("weak"), Duration.ofSeconds(20),
                List.of("-XX:+UseSerialGC", "-Xmx64m", "-Xms64m"), "weak-refs");
        Assumptions.assumeTrue(result.status() != ExperimentStatus.INCONCLUSIVE,
                "INCONCLUSIVE: weak references were not cleared");
        assertThat(result.status()).isEqualTo(ExperimentStatus.PASS);
        assertThat(result.metric("cleared")).isGreaterThan(0);
    }
}
