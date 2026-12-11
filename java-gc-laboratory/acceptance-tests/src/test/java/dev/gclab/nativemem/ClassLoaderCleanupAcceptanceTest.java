package dev.gclab.nativemem;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("acceptance")
class ClassLoaderCleanupAcceptanceTest {
    @Test
    void shouldReleaseClassLoaderReferences() {
        ClassLoaderLeakSimulator simulator = new ClassLoaderLeakSimulator();
        simulator.load(4);
        simulator.releaseAll();
        assertThat(simulator.retainedLoaders()).isZero();
    }
}
