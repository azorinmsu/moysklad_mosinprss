package dev.gclab.gc;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GcLogParserTest {
    @Test
    void shouldParseGcPauseDuration() throws IOException {
        String log = fixture();
        List<GcEvent> events = new GcLogParser().parseEvents(log);
        GcEvent firstPause = events.stream().filter(GcEvent::isPause).findFirst().orElseThrow();
        assertThat(firstPause.durationNanos()).isEqualTo(10_000_000L);
        assertThat(firstPause.heapBeforeBytes()).isEqualTo(23L * 1024 * 1024);
        assertThat(firstPause.heapAfterBytes()).isEqualTo(4L * 1024 * 1024);
    }

    @Test
    void shouldDistinguishConcurrentGcPhaseFromPause() throws IOException {
        List<GcEvent> events = new GcLogParser().parseEvents(fixture());
        assertThat(events.stream().filter(GcEvent::isConcurrent).map(GcEvent::durationNanos))
                .contains(5_500_000L, 1_199_000L);
        assertThat(events.stream().filter(GcEvent::isPause).mapToLong(GcEvent::durationNanos).sum())
                .isLessThan(20_000_000L);
        assertThat(events.stream().filter(GcEvent::isConcurrent)).allMatch(event -> !event.isPause());
    }

    @Test
    void parsesLocaleDecimalCommaAndAgeAndHumongousRegions() throws IOException {
        GcLogParser parser = new GcLogParser();
        String log = fixture();
        assertThat(parser.parseEvents(log).stream().filter(GcEvent::isPause).map(GcEvent::durationNanos))
                .contains(1_250_000L);
        assertThat(parser.parseAges(log)).anyMatch(sample -> sample.age() == 1 && sample.bytes() == 398800);
        assertThat(parser.maxHumongousRegions(log)).isEqualTo(2);
        assertThat(parser.detectCollector(log)).contains("G1");
    }

    static String fixture() throws IOException {
        return new String(GcLogParserTest.class.getResourceAsStream("/gc-logs/mixed-g1.log").readAllBytes(),
                StandardCharsets.UTF_8);
    }
}
