package dev.gclab.gc;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SafepointLogParserTest {
    @Test
    void shouldParseSafepointDuration() throws IOException {
        List<SafepointEvent> events = new SafepointLogParser().parse(GcLogParserTest.fixture());
        SafepointEvent gc = events.stream()
                .filter(event -> event.name().equals("G1CollectForAllocation"))
                .findFirst()
                .orElseThrow();
        assertThat(gc.atSafepointNanos()).isEqualTo(10_000_000L);
        assertThat(gc.reachingNanos()).isEqualTo(2_000L);
        assertThat(gc.gcRelated()).isTrue();
        SafepointEvent cleanup = events.stream()
                .filter(event -> event.name().equals("Cleanup"))
                .findFirst()
                .orElseThrow();
        assertThat(cleanup.gcRelated()).isFalse();
    }
}
