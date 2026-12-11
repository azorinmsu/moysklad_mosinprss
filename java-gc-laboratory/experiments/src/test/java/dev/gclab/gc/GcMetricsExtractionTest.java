package dev.gclab.gc;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GcMetricsExtractionTest {
    @Test
    void shouldCollectMetricsForEachCollector() throws IOException {
        List<GcEvent> events = new GcLogParser().parseEvents(GcLogParserTest.fixture());
        assertThat(events.stream().filter(GcEvent::isPause)).isNotEmpty();
        assertThat(events.stream().filter(GcEvent::isConcurrent)).isNotEmpty();
        long pauseNanos = events.stream().filter(GcEvent::isPause).mapToLong(GcEvent::durationNanos).sum();
        long concurrentNanos = events.stream().filter(GcEvent::isConcurrent).mapToLong(GcEvent::durationNanos).sum();
        assertThat(concurrentNanos).isPositive();
        assertThat(pauseNanos).isPositive();
    }
}
