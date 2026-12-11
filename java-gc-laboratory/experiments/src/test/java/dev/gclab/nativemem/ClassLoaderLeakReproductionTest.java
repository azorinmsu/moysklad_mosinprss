package dev.gclab.nativemem;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("reproduction")
class ClassLoaderLeakReproductionTest {
    @Test
    void shouldReproduceClassLoaderRetention() {
        ClassLoaderLeakSimulator simulator = new ClassLoaderLeakSimulator();
        assertThat(simulator.load(5)).isEqualTo(5);
        assertThat(simulator.retainedLoaders()).isEqualTo(5);
    }
}
