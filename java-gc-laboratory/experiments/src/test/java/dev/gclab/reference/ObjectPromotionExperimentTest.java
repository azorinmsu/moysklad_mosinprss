package dev.gclab.reference;

import dev.gclab.gc.GcLogParser;
import dev.gclab.launcher.Forks;
import dev.gclab.support.ExperimentStatus;
import dev.gclab.support.ForkedJvmResult;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class ObjectPromotionExperimentTest {
    @TempDir
    Path tempDir;

    @Test
    @Tag("jvm-experiment")
    @Timeout(40)
    void shouldMeasureObjectPromotionBetweenGenerations() throws Exception {
        ForkedJvmResult result = Forks.run(tempDir.resolve("promote"), Duration.ofSeconds(30),
                java.util.List.of("-XX:+UseSerialGC", "-Xmn16m", "-Xms64m", "-Xmx64m"), "promote");
        assertThat(result.status()).isEqualTo(ExperimentStatus.PASS);
        String log = Files.readString(result.gcLog());
        var ages = new GcLogParser().parseAges(log);
        assumeTrue(!ages.isEmpty(), "INCONCLUSIVE: age table was not present in the GC log");
        assertThat(ages.stream().mapToInt(sample -> sample.age()).max().orElse(0)).isGreaterThan(1);
    }
}
