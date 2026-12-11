package dev.gclab.reference;

import dev.gclab.launcher.Forks;
import dev.gclab.support.ExperimentStatus;
import dev.gclab.support.ForkedJvmResult;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.lang.ref.PhantomReference;
import java.lang.ref.ReferenceQueue;
import java.nio.file.Path;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class PhantomReferenceExperimentTest {
    @TempDir
    Path tempDir;

    @Test
    void shouldReturnNullFromPhantomReferenceGet() {
        PhantomReference<Object> phantom = new PhantomReference<>(new Object(), new ReferenceQueue<>());
        assertThat(phantom.get()).isNull();
    }

    @Test
    @Tag("jvm-experiment")
    @Timeout(30)
    void shouldObservePhantomReferenceEnqueue() throws Exception {
        ForkedJvmResult result = Forks.run(tempDir.resolve("phantom"), Duration.ofSeconds(20),
                java.util.List.of("-XX:+UseSerialGC", "-Xms32m", "-Xmx32m"), "phantom-refs");
        assertThat(result.metric("getIsNull")).isEqualTo(1.0);
        assumeTrue(result.status() != ExperimentStatus.INCONCLUSIVE, "INCONCLUSIVE");
        assertThat(result.status()).isEqualTo(ExperimentStatus.PASS);
        assertThat(result.metric("enqueued")).isEqualTo(1.0);
    }
}
