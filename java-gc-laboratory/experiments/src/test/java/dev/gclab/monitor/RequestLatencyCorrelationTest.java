package dev.gclab.monitor;

import dev.gclab.gc.GcEvent;
import dev.gclab.gc.GcEventKind;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RequestLatencyCorrelationTest {
    @Test
    void shouldCorrelateRequestLatencyWithGcEvents() {
        GcEvent pause = new GcEvent(7, GcEventKind.PAUSE, "Pause Young", 500_000_000L, 20_000_000L,
                null, null, null, null, null, null, null, null);
        GcEvent concurrent = new GcEvent(7, GcEventKind.CONCURRENT, "Concurrent Mark", 800_000_000L, 30_000_000L,
                null, null, null, null, null, null, null, null);
        DelayCause overlapped = PauseClassifier.classify(490_000_000L, 510_000_000L, List.of(pause, concurrent), List.of());
        DelayCause duringConcurrent = PauseClassifier.classify(790_000_000L, 810_000_000L, List.of(concurrent), List.of());
        assertThat(overlapped).isEqualTo(DelayCause.GC_PAUSE);
        assertThat(duringConcurrent).isEqualTo(DelayCause.CONCURRENT_GC);
    }
}
