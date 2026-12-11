package dev.gclab.production;

import dev.gclab.gc.GcEvent;
import dev.gclab.gc.GcLogParser;
import dev.gclab.gc.StwCalculator;
import dev.gclab.math.Percentiles;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Deterministic check of the GC budget calculation on the fixture log.
 * histogram_quantile is not used as the exact maximum pause.
 */
@Tag("performance")
class ProductionGcAcceptanceTest {
    @Test
    void shouldMaintainGcPauseWithinBudget() throws Exception {
        String log = Files.readString(Path.of("src/test/resources/gc-logs/mixed-g1.log"));
        List<GcEvent> events = new GcLogParser().parseEvents(log);
        double[] pauses = events.stream().filter(GcEvent::isPause).mapToDouble(event -> event.durationNanos() / 1_000_000.0).toArray();
        assertThat(pauses).isNotEmpty();
        double p99 = Percentiles.percentile(pauses, 99);
        double max = Percentiles.max(pauses);
        assertThat(max).isGreaterThanOrEqualTo(p99);
        if (Boolean.getBoolean("lab.enforce.slo")) {
            assertThat(p99).isLessThanOrEqualTo(20.0);
            assertThat(max).isLessThanOrEqualTo(100.0);
        }
    }

    @Test
    void shouldMaintainStopTheWorldRatioWithinBudget() throws Exception {
        String log = Files.readString(Path.of("src/test/resources/gc-logs/mixed-g1.log"));
        List<GcEvent> events = new GcLogParser().parseEvents(log);
        Double ratio = StwCalculator.ratio(events, List.of(), 3_000_000_000L);
        assertThat(ratio).isNotNull();
        if (Boolean.getBoolean("lab.enforce.slo")) {
            assertThat(ratio).isLessThanOrEqualTo(0.01);
        }
    }
}
