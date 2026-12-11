package dev.gclab.nativemem;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("reproduction")
class DirectMemoryLeakReproductionTest {
    @Test
    void shouldObserveDirectMemoryGrowth() {
        long before = MemoryBeans.directUsed();
        DirectBufferHolder holder = new DirectBufferHolder();
        holder.allocate(4, 256 * 1024);
        assertThat(holder.retainedBuffers()).isEqualTo(4);
        assertThat(MemoryBeans.directUsed() - before).isGreaterThanOrEqualTo(4L * 256 * 1024);
    }

    @Test
    void shouldObserveStableHeapDuringDirectMemoryGrowth() {
        long heapBefore = MemoryBeans.heapUsed();
        DirectBufferHolder holder = new DirectBufferHolder();
        holder.allocate(4, 1024 * 1024);
        long heapDelta = MemoryBeans.heapUsed() - heapBefore;
        assertThat(heapDelta).isLessThan(2L * 1024 * 1024);
        assertThat(holder.retainedBuffers()).isEqualTo(4);
    }
}
