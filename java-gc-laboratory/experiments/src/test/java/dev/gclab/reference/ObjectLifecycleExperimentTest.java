package dev.gclab.reference;

import dev.gclab.allocation.AllocationGenerator;
import dev.gclab.allocation.AllocationSpec;
import dev.gclab.allocation.Lifetime;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ObjectLifecycleExperimentTest {
    @Test
    void allocatesConfiguredLifetimesWithoutRetainingTemporaries() {
        AllocationGenerator generator = new AllocationGenerator();
        generator.allocate(AllocationSpec.of(Lifetime.TEMPORARY, 128, 100));
        generator.allocate(AllocationSpec.of(Lifetime.SHORT, 64, 30));
        generator.allocate(AllocationSpec.of(Lifetime.PINNED, 32, 4));
        assertThat(generator.pinnedCount()).isEqualTo(4);
        assertThat(generator.shortCount()).isLessThanOrEqualTo(8);
        assertThat(generator.allocatedObjects()).isEqualTo(134);
        generator.releasePinned();
        assertThat(generator.pinnedCount()).isZero();
    }
}
