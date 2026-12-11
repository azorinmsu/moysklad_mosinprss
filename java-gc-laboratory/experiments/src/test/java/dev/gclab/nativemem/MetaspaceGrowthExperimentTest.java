package dev.gclab.nativemem;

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

@Tag("jvm-experiment")
class MetaspaceGrowthExperimentTest {
    @TempDir
    Path tempDir;

    @Test
    @Timeout(40)
    void shouldObserveMetaspaceGrowth() throws Exception {
        ForkedJvmResult result = Forks.run(tempDir.resolve("meta"), Duration.ofSeconds(30),
                List.of("-XX:MaxMetaspaceSize=32m", "-Xmx64m"), "metaspace", "400");
        assertThat(result.metric("loaded")).isGreaterThan(10);
    }
}
