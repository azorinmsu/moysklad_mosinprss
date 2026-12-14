package dev.gclab.nativemem;

import org.junit.jupiter.api.Test;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class StudentTask09Test {
    @Test
    void shouldRespectDirectMemoryBudgetAfterOptimization() throws Exception {
        long before = MemoryBeans.directUsed();

        try (ManagedDirectMemory memory = new ManagedDirectMemory()) {
            memory.allocate(256 * 1024);
            assertThat(memory.retainedBytes()).isEqualTo(256 * 1024L);
            assertThat(MemoryBeans.directUsed()).isGreaterThan(before);
            memory.close();
            assertThat(memory.retainedBytes()).isZero();
            assertThat(MemoryBeans.directUsed()).isLessThanOrEqualTo(before);
        }

        ClassLoaderLeakSimulator loaderSimulator = new ClassLoaderLeakSimulator();
        loaderSimulator.load(2);
        loaderSimulator.releaseAll();
        assertThat(loaderSimulator.retainedLoaders()).isZero();

        try (ThreadLeakSimulator threadSimulator = new ThreadLeakSimulator()) {
            ExecutorService executor = threadSimulator.createControlled(2);
            AtomicInteger executed = new AtomicInteger();
            for (int i = 0; i < 6; i++)
                executor.submit(executed::incrementAndGet);

            assertThat(ThreadLeakSimulator.awaitTermination(executor)).isTrue();
            assertThat(executed).hasValue(6);
        }
    }
}
