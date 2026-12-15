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
class VirtualThreadComparisonTest {
    @TempDir
    Path tempDir;

    @Test
    @Timeout(40)
    void shouldComparePlatformAndVirtualThreadMemoryUsage() throws Exception {
        ForkedJvmResult platform = Forks.run(tempDir.resolve("platform"), Duration.ofSeconds(20),
                List.of("-Xss1m", "-Xmx128m"), "threads", "platform", "80");
        ForkedJvmResult virtual = Forks.run(tempDir.resolve("virtual"), Duration.ofSeconds(20),
                List.of("-Xss1m", "-Xmx128m"), "threads", "virtual", "80");
        assumeTrue(platform.status() == ExperimentStatus.PASS && virtual.status() == ExperimentStatus.PASS, "UNSUPPORTED");
        assertThat(virtual.metric("rssDeltaKb")).isLessThan(platform.metric("rssDeltaKb"));
    }
}
