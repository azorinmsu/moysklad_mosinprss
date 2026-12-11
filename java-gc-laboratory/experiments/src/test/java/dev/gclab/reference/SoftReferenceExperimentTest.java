package dev.gclab.reference;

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

class SoftReferenceExperimentTest {
    @TempDir
    Path tempDir;

    @Test
    @Tag("jvm-experiment")
    @Timeout(30)
    void shouldMeasureSoftReferenceSurvivalUnderLowMemoryPressure() throws Exception {
        ForkedJvmResult result = run("low", "128m", "1000");
        assertThat(result.exitedNormally()).isTrue();
        assertThat(result.metric("created")).isEqualTo(8.0);
        assertThat(result.metric("survived")).isNotNull();
    }

    @Test
    @Tag("jvm-experiment")
    @Timeout(30)
    void shouldMeasureSoftReferenceClearingUnderHighMemoryPressure() throws Exception {
        ForkedJvmResult result = run("high", "64m", "0");
        assertThat(result.exitCode()).isIn(0, 1);
        assumeTrue(result.status() != ExperimentStatus.INCONCLUSIVE, "INCONCLUSIVE");
        assertThat(result.status()).isEqualTo(ExperimentStatus.PASS);
        assertThat(result.metric("cleared")).isGreaterThan(0.0);
    }

    @Test
    @Tag("jvm-experiment")
    @Tag("slow")
    @Timeout(90)
    void shouldCompareSoftReferencePolicies() throws Exception {
        for (String policy : List.of("0", "1000", "5000")) {
            ForkedJvmResult result = run("high", "128m", policy);
            assertThat(result.metric("created")).isNotNull();
            assertThat(result.metric("cleared")).isNotNull();
            assertThat(result.status()).isIn(ExperimentStatus.PASS, ExperimentStatus.INCONCLUSIVE);
        }
    }

    private ForkedJvmResult run(String mode, String heap, String policy) throws Exception {
        return Forks.run(tempDir.resolve(mode + "-" + heap + "-" + policy), Duration.ofSeconds(20),
                List.of("-Xms" + heap, "-Xmx" + heap, "-XX:+UseSerialGC", "-XX:SoftRefLRUPolicyMSPerMB=" + policy),
                "soft-refs", mode);
    }
}
