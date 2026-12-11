package dev.gclab.nativemem;

import dev.gclab.support.ForkedJvmRequest;
import dev.gclab.support.ForkedJvmResult;
import dev.gclab.support.ForkedJvmRunner;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("jvm-experiment")
class DirectMemoryExhaustionExperimentTest {
    @TempDir
    Path tempDir;

    @Test
    @Timeout(30)
    void shouldReproduceDirectMemoryExhaustion() throws Exception {
        ForkedJvmResult result = new ForkedJvmRunner().run(new ForkedJvmRequest()
                .classpath(System.getProperty("java.class.path"))
                .mainClass("dev.gclab.launcher.ExperimentMain")
                .outputDirectory(tempDir.resolve("direct"))
                .timeout(Duration.ofSeconds(20))
                .gcLog(false)
                .jvmArgument("-XX:MaxDirectMemorySize=8m")
                .jvmArgument("-Xmx64m")
                .applicationArgument("direct-oom"));
        assertThat(result.metric("oom")).isEqualTo(1.0);
    }
}
