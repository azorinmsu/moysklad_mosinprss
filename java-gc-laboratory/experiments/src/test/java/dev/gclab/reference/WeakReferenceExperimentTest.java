package dev.gclab.reference;

import dev.gclab.launcher.Forks;
import dev.gclab.support.ExperimentStatus;
import dev.gclab.support.ForkedJvmResult;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.nio.file.Path;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class WeakReferenceExperimentTest {
    @TempDir
    Path tempDir;

    @Test
    void shouldNotClearWeakReferenceWhileObjectIsStronglyReachable() {
        Object strong = new Object();
        WeakReference<Object> weak = new WeakReference<>(strong);
        assertThat(weak.get()).isSameAs(strong);
        assertThat(weak.isEnqueued()).isFalse();
    }

    @Test
    @Tag("jvm-experiment")
    @Timeout(30)
    void shouldObserveWeakReferenceClearingAfterRemovingStrongReference() throws Exception {
        ForkedJvmResult result = Forks.run(tempDir.resolve("weak"), Duration.ofSeconds(20),
                java.util.List.of("-XX:+UseSerialGC", "-Xms32m", "-Xmx32m"), "weak-refs");
        assumeTrue(result.status() != ExperimentStatus.INCONCLUSIVE, "INCONCLUSIVE: " + result.stdout());
        assertThat(result.status()).isEqualTo(ExperimentStatus.PASS);
        assertThat(result.metric("cleared")).isEqualTo(1.0);
    }

    @Test
    @Tag("jvm-experiment")
    @Timeout(30)
    void shouldObserveWeakReferenceClearingWithoutHeapExhaustion() throws Exception {
        ForkedJvmResult result = Forks.run(tempDir.resolve("weak-no-oom"), Duration.ofSeconds(20),
                java.util.List.of("-XX:+UseSerialGC", "-Xms64m", "-Xmx64m"), "weak-refs");
        assumeTrue(result.status() != ExperimentStatus.INCONCLUSIVE, "INCONCLUSIVE");
        assertThat(result.exitCode()).isZero();
        assertThat(result.metricText("oom")).isNotEqualTo("true");
        assertThat(result.metric("cleared")).isEqualTo(1.0);
    }

    @Test
    void referenceIsNotClearedByAnExplicitNullOfACopy() {
        Object strong = new Object();
        Object copy = strong;
        WeakReference<Object> weak = new WeakReference<>(strong);
        copy = null;
        assertThat(weak.get()).isSameAs(strong);
    }
}
