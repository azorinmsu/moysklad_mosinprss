package dev.gclab.gc;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class StudentTask03Test {
    @Test
    void shouldListCollectorsWithoutRankingThem() {
        List<String> ids = CollectorCatalog.SUPPORTED.stream()
                .map(CollectorCatalog::id)
                .toList();

        assertThat(ids).containsExactlyInAnyOrder(
                "serial", "parallel", "g1", "zgc", "zgc-generational", "shenandoah");
        assertThat(CollectorCatalog.SUPPORTED).allSatisfy(collector -> {
            assertThat(collector.jvmArguments()).isNotEmpty();
            assertThat(collector.beanNameMarkers()).isNotEmpty();
            assertThat(CollectorCatalog.byId(collector.id().toUpperCase())).contains(collector);
        });
        assertThat(CollectorCatalog.byId("zgc").orElseThrow().jvmArguments())
                .contains("-XX:-ZGenerational");
        assertThat(CollectorCatalog.byId("zgc-generational").orElseThrow().jvmArguments())
                .contains("-XX:+ZGenerational");
    }
}
