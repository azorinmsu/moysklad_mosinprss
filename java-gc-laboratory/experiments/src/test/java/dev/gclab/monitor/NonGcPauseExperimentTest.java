package dev.gclab.monitor;

import dev.gclab.gc.GcEvent;
import dev.gclab.gc.GcEventKind;
import dev.gclab.gc.SafepointEvent;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class NonGcPauseExperimentTest {
    @Test
    void shouldNotClassifyEveryThreadDelayAsGcPause() {
        GcEvent pause = new GcEvent(1, GcEventKind.PAUSE, "Pause Young", 1_000_000_000L, 10_000_000L,
                null, null, null, null, null, null, null, null);
        DelayCause cause = PauseClassifier.classify(
                2_000_000_000L,
                2_050_000_000L,
                List.of(pause),
                List.of());
        assertThat(cause).isEqualTo(DelayCause.APPLICATION_OR_SCHEDULER);
    }
}
