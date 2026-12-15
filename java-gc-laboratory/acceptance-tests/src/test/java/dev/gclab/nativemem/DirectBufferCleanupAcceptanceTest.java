package dev.gclab.nativemem;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("acceptance")
class DirectBufferCleanupAcceptanceTest {
    @Test
    void shouldRespectDirectMemoryBudgetAfterOptimization() {
        long before = MemoryBeans.directUsed();
        try (ManagedDirectMemory memory = new ManagedDirectMemory()) {
            memory.allocate(256 * 1024);
            assertThat(memory.retainedBytes()).isGreaterThanOrEqualTo(256 * 1024L);
            assertThat(MemoryBeans.directUsed()).isGreaterThan(before);
            memory.close();
            assertThat(memory.retainedBytes()).isZero();
            assertThat(MemoryBeans.directUsed()).isLessThanOrEqualTo(before);
        }
    }
}
