package dev.gclab.nativemem;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("reproduction")
class ThreadLeakReproductionTest {
    @Test
    void shouldReproduceUncontrolledThreadGrowth() throws Exception {
        try (ThreadLeakSimulator simulator = new ThreadLeakSimulator()) {
            assertThat(simulator.startUncontrolled(6)).isEqualTo(6);
            Thread.sleep(50);
            assertThat(simulator.liveThreads()).isGreaterThanOrEqualTo(1);
        }
    }
}
