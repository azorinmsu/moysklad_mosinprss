package dev.gclab.report;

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
class HeapExhaustionExperimentTest {
    @TempDir
    Path tempDir;

    @Test
    @Timeout(40)
    void shouldReproduceHeapExhaustionWithControlledWorkload() throws Exception {
        ForkedJvmResult result = run(false);
        assertThat(result.metric("oom")).isEqualTo(1.0);
    }

    @Test
    @Timeout(40)
    void shouldCaptureOutOfMemoryErrorInChildJvm() throws Exception {
        ForkedJvmResult result = run(false);
        assertThat(result.timedOut()).isFalse();
        assertThat(result.metricText("oom")).isEqualTo("true");
    }

    @Test
    @Timeout(40)
    void shouldGenerateHeapDumpOnOutOfMemoryError() throws Exception {
        ForkedJvmResult result = run(true);
        assertThat(result.metric("oom")).isEqualTo(1.0);
        assertThat(result.heapDump()).isNotNull();
        assertThat(result.heapDump()).exists();
    }

    private ForkedJvmResult run(boolean dump) throws Exception {
        var request = new dev.gclab.support.ForkedJvmRequest()
                .classpath(System.getProperty("java.class.path"))
                .mainClass(dev.gclab.launcher.ExperimentMain.class.getName())
                .outputDirectory(tempDir.resolve(dump ? "dump" : "oom"))
                .timeout(Duration.ofSeconds(30))
                .gcLog(true)
                .heapDumpOnOutOfMemory(dump)
                .jvmArgument("-Xmx32m")
                .jvmArgument("-Xms32m")
                .jvmArgument("-XX:+UseSerialGC")
                .applicationArgument("heap-oom")
                .applicationArgument("80000");
        return new dev.gclab.support.ForkedJvmRunner().run(request);
    }
}
