package dev.gclab.category;

import dev.gclab.launcher.Forks;
import dev.gclab.support.ExperimentStatus;
import dev.gclab.support.ForkedJvmResult;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("jvm-experiment")
class StackSizeExperimentTest {
    @TempDir
    Path tempDir;

    @Test
    @Timeout(120)
    void shouldMeasureMaximumRecursionDepth() throws Exception {
        ForkedJvmResult small = depth("-Xss256k");
        ForkedJvmResult larger = depth("-Xss1m");
        assertThat(small.status()).isEqualTo(ExperimentStatus.PASS);
        assertThat(larger.status()).isEqualTo(ExperimentStatus.PASS);
        assertThat(larger.metric("maxDepth")).isGreaterThan(small.metric("maxDepth"));
    }

    private ForkedJvmResult depth(String xss) throws Exception {
        return Forks.run(tempDir.resolve(xss.replace("-", "")), Duration.ofSeconds(25),
                java.util.List.of(xss, "-Xmx128m"), "stack-depth");
    }
}
