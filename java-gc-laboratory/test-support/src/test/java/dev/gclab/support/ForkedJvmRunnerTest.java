package dev.gclab.support;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class ForkedJvmRunnerTest {
    @TempDir
    Path tempDir;

    @Test
    void shouldCaptureStdoutExitCodeAndJson() throws Exception {
        ForkedJvmResult result = new ForkedJvmRunner().run(new ForkedJvmRequest()
                .classpath(System.getProperty("java.class.path"))
                .mainClass(ProbeMain.class.getName())
                .outputDirectory(tempDir.resolve("probe"))
                .gcLog(false)
                .timeout(Duration.ofSeconds(30)));

        assertThat(result.exitCode()).isZero();
        assertThat(result.timedOut()).isFalse();
        assertThat(result.stdout()).contains("EXPERIMENT_JSON");
        assertThat(result.status()).isEqualTo(ExperimentStatus.PASS);
        assertThat(result.metric("answer")).isEqualTo(42.0);
    }

    @Test
    void shouldDestroyHungProcess() throws Exception {
        ForkedJvmResult result = new ForkedJvmRunner().run(new ForkedJvmRequest()
                .classpath(System.getProperty("java.class.path"))
                .mainClass(SleepMain.class.getName())
                .applicationArgument("120000")
                .outputDirectory(tempDir.resolve("sleep"))
                .gcLog(false)
                .timeout(Duration.ofSeconds(2)));

        assertThat(result.timedOut()).isTrue();
        assertThat(result.destroyedForcibly()).isTrue();
    }
}
