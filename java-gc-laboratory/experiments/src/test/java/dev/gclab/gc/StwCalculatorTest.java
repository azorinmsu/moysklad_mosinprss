package dev.gclab.gc;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class StwCalculatorTest {
    @Test
    void shouldNotDoubleCountOverlappingPauseEvents() throws IOException {
        String log = GcLogParserTest.fixture();
        List<GcEvent> gcEvents = new GcLogParser().parseEvents(log);
        List<SafepointEvent> safepoints = new SafepointLogParser().parse(log);
        List<StwCalculator.Interval> overlapping = new ArrayList<>();
        overlapping.add(StwCalculator.pauseIntervals(gcEvents).get(0));
        overlapping.add(StwCalculator.safepointIntervals(safepoints).get(0));
        long union = StwCalculator.unionNanos(overlapping);
        long separate = overlapping.get(0).endNanos() - overlapping.get(0).startNanos()
                + overlapping.get(1).endNanos() - overlapping.get(1).startNanos();
        assertThat(union).isLessThan(separate);
        assertThat(union).isBetween(9_000_000L, 15_000_000L);
    }

    @Test
    void shouldCalculateStopTheWorldRatio() throws IOException {
        String log = GcLogParserTest.fixture();
        List<GcEvent> pausesOnly = new GcLogParser().parseEvents(log).stream().filter(GcEvent::isPause).toList();
        Double ratio = StwCalculator.ratio(pausesOnly, List.of(), 1_000_000_000L);
        assertThat(ratio).isNotNull();
        assertThat(ratio).isGreaterThan(0.0);
        assertThat(ratio).isLessThan(1.0);
    }
}
