package dev.gclab.gc;

import dev.gclab.workload.WorkloadProfiles;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GarbageCollectorComparisonTest {
    @Test
    void comparisonMatrixKeepsWorkloadAndRepetitionsExplicit() {
        assertThat(WorkloadProfiles.byName("full").warmupSeconds()).isGreaterThanOrEqualTo(120);
        assertThat(CollectorCatalog.SUPPORTED).extracting(CollectorCatalog::id)
                .contains("serial", "parallel", "g1", "zgc", "zgc-generational", "shenandoah");
    }
}
