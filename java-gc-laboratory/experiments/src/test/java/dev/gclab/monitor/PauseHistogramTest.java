package dev.gclab.monitor;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PauseHistogramTest {
    @Test
    void shouldCalculatePausePercentiles() {
        PauseHistogram histogram = new PauseHistogram(List.of(
                new PauseSample(1, 1_000_000L),
                new PauseSample(2, 2_000_000L),
                new PauseSample(3, 3_000_000L),
                new PauseSample(4, 4_000_000L),
                new PauseSample(5, 100_000_000L)
        ));
        assertThat(histogram.percentile(50)).isEqualTo(3.0);
        assertThat(histogram.percentile(99)).isGreaterThan(histogram.percentile(50));
        assertThat(histogram.maxMillis()).isEqualTo(100.0);
        assertThat(histogram.averageMillis()).isGreaterThan(3.0);
    }
}
