package dev.gclab.gc;

import dev.gclab.workload.WorkloadProfiles;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExperimentConfigurationConsistencyTest {
    @Test
    void shouldUseIdenticalWorkloadForEachCollector() {
        WorkloadProfiles full = WorkloadProfiles.full();
        for (CollectorCatalog collector : CollectorCatalog.SUPPORTED) {
            assertThat(collector.jvmArguments()).isNotEmpty();
            assertThat(full.uniqueProducts()).isEqualTo(20_000);
            assertThat(full.measureSeconds()).isEqualTo(300);
            assertThat(full.warmupSeconds()).isGreaterThanOrEqualTo(120);
        }
        assertThat(WorkloadProfiles.smoke().name()).isEqualTo("smoke");
        assertThat(WorkloadProfiles.development().measureSeconds()).isBetween(60, 180);
    }
}
