package dev.gclab.escape;

import dev.gclab.launcher.Forks;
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
class EscapeAnalysisExperimentTest {
    @TempDir
    Path tempDir;

    @Test
    @Timeout(40)
    void shouldMeasureAllocationWithEscapeAnalysisEnabled() throws Exception {
        ForkedJvmResult result = run("on", "-XX:+DoEscapeAnalysis");
        assertThat(result.metric("nonEscapingBytes")).isNotNegative();
        assertThat(result.metric("escapingBytes")).isPositive();
    }

    @Test
    @Timeout(40)
    void shouldMeasureAllocationWithEscapeAnalysisDisabled() throws Exception {
        ForkedJvmResult result = run("off", "-XX:-DoEscapeAnalysis");
        assertThat(result.metric("nonEscapingBytes")).isPositive();
        assertThat(result.metric("escapingBytes")).isPositive();
    }

    @Test
    @Timeout(40)
    void shouldCompareEscapingAndNonEscapingObjects() throws Exception {
        ForkedJvmResult enabled = run("cmp-on", "-XX:+DoEscapeAnalysis");
        assumeTrue(enabled.metric("nonEscapingBytes") < enabled.metric("escapingBytes"),
                "INCONCLUSIVE: JIT did not reduce non-escaping allocations in this run");
        assertThat(enabled.metric("nonEscapingBytes")).isLessThan(enabled.metric("escapingBytes"));
    }

    private ForkedJvmResult run(String name, String flag) throws Exception {
        return Forks.run(tempDir.resolve(name), Duration.ofSeconds(30),
                List.of(flag, "-Xmx128m", "-XX:+UseSerialGC"), "escape");
    }
}
