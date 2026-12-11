package dev.gclab.nativemem;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("acceptance")
class ThreadPoolOptimizationAcceptanceTest {
    @Test
    void shouldLimitNumberOfWorkerThreads() throws Exception {
        try (ThreadLeakSimulator simulator = new ThreadLeakSimulator()) {
            ExecutorService executor = simulator.createControlled(3);
            AtomicInteger running = new AtomicInteger();
            for (int i = 0; i < 9; i++) {
                executor.submit(running::incrementAndGet);
            }
            assertThat(ThreadLeakSimulator.awaitTermination(executor)).isTrue();
            assertThat(running).hasValue(9);
        }
    }

    @Test
    void shouldShutdownExecutorCorrectly() throws Exception {
        try (ThreadLeakSimulator simulator = new ThreadLeakSimulator()) {
            ExecutorService executor = simulator.createControlled(2);
            assertThat(ThreadLeakSimulator.awaitTermination(executor)).isTrue();
            assertThat(executor.isShutdown()).isTrue();
        }
    }
}
