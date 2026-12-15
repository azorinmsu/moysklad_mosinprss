package dev.gclab.gc;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GarbageCollectorConfigurationTest {
    @Test
    void shouldVerifyActualGarbageCollector() {
        assertThat(CollectorCatalog.byId("g1")).isPresent();
        assertThat(CollectorCatalog.byId("zgc").orElseThrow().jvmArguments()).contains("-XX:-ZGenerational");
        assertThat(CollectorCatalog.byId("zgc-generational").orElseThrow().jvmArguments()).contains("-XX:+ZGenerational");
        assertThat(CollectorCatalog.SUPPORTED).hasSize(6);
    }

    @Test
    void shouldReportUnsupportedCollectorExplicitly() {
        assertThat(CollectorCatalog.byId("epsilon")).isEmpty();
    }
}
