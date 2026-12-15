package dev.gclab.monitor;

import dev.gclab.gc.GcEvent;
import dev.gclab.gc.GcEventKind;
import dev.gclab.gc.SafepointEvent;
import dev.gclab.gc.StwCalculator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class StudentTask02Test {
    @Test
    void shouldCalculatePausePercentilesFromKnownSamples() {
        PauseHistogram histogram = new PauseHistogram(List.of(
                new PauseSample(1_000_000L, 2_000_000L),
                new PauseSample(2_000_000L, 4_000_000L),
                new PauseSample(3_000_000L, 6_000_000L),
                new PauseSample(4_000_000L, 8_000_000L),
                new PauseSample(5_000_000L, 100_000_000L)
        ));

        assertThat(histogram.count()).isEqualTo(5);
        assertThat(histogram.percentile(50)).isCloseTo(6.0, within(1e-6));
        assertThat(histogram.percentile(95)).isCloseTo(81.6, within(1e-6));
        assertThat(histogram.percentile(99)).isCloseTo(96.32, within(1e-6));
        assertThat(histogram.percentile(99.9)).isCloseTo(99.632, within(1e-6));
        assertThat(histogram.averageMillis()).isCloseTo(24.0, within(1e-6));
        assertThat(histogram.maxMillis()).isCloseTo(100.0, within(1e-6));
    }

    @Test
    void shouldExcludeConcurrentPhasesAndMergeOverlappingStwIntervals() {
        GcEvent youngPause = new GcEvent(
                1, GcEventKind.PAUSE, "Pause Young",
                200_000_000L, 15_000_000L,
                null, null, null, null, null, null, null, null);
        GcEvent concurrentMark = new GcEvent(
                2, GcEventKind.CONCURRENT, "Concurrent Mark",
                400_000_000L, 80_000_000L,
                null, null, null, null, null, null, null, null);
        SafepointEvent overlappingSafepoint = new SafepointEvent(
                "G1CollectForAllocation",
                201_000_000L, 100_000_000L,
                1_000L, 500L, 15_000_000L, 1_000L, 15_002_500L);

        Double ratio = StwCalculator.ratio(
                List.of(youngPause, concurrentMark),
                List.of(overlappingSafepoint),
                1_000_000_000L);
        assertThat(ratio).isCloseTo(0.015999, within(1e-9));

        assertThat(PauseClassifier.classify(350_000_000L, 370_000_000L,
                List.of(youngPause, concurrentMark), List.of()))
                .isEqualTo(DelayCause.CONCURRENT_GC);
        assertThat(PauseClassifier.classify(700_000_000L, 730_000_000L,
                List.of(youngPause, concurrentMark), List.of()))
                .isEqualTo(DelayCause.APPLICATION_OR_SCHEDULER);
    }
}
