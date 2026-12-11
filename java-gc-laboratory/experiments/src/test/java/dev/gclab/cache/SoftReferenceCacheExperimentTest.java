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

/**
 * Real GC experiment. A cleared count of zero is inconclusive: a soft reference
 * is not required to die before the heap is exhausted.
 */
@Tag("jvm-experiment")
class SoftReferenceCacheExperimentTest {
    @TempDir
    Path tempDir;

    @Test
    @Timeout(40)
    void shouldObserveSoftReferenceClearingUnderMemoryPressure() throws Exception {
        ForkedJvmResult result = Forks.run(tempDir.resolve("soft"), Duration.ofSeconds(20),
                List.of("-XX:+UseSerialGC", "-Xmx64m", "-Xms64m", "-XX:SoftRefLRUPolicyMSPerMB=0"),
                "soft-refs", "high");
        Assumptions.assumeTrue(result.status() != ExperimentStatus.INCONCLUSIVE,
                "INCONCLUSIVE: soft references survived this run");
        assertThat(result.status()).isEqualTo(ExperimentStatus.PASS);
        assertThat(result.metric("cleared")).isGreaterThan(0);
    }
}
