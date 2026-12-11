package dev.gclab.category;

import dev.gclab.launcher.Forks;
import dev.gclab.support.ForkedJvmResult;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("jvm-experiment")
class RecursiveTraversalExperimentTest {
    @TempDir
    Path tempDir;

    @Test
    @Timeout(30)
    void shouldReproduceStackOverflowInChildJvm() throws Exception {
        ForkedJvmResult result = Forks.run(tempDir.resolve("soe"), Duration.ofSeconds(20),
                java.util.List.of("-Xss256k", "-Xmx64m"), "stack", "20000");
        assertThat(result.metric("stackOverflow")).isEqualTo(1.0);
    }
}
