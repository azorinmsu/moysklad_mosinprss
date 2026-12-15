package dev.gclab.monitor;

import dev.gclab.math.Percentiles;

import java.util.Arrays;
import java.util.List;

public final class PauseHistogram {
    private final double[] delaysMillis;

    public PauseHistogram(List<PauseSample> samples) {
        this.delaysMillis = samples.stream().mapToDouble(PauseSample::delayMillis).toArray();
    }

    public int count() {
        return delaysMillis.length;
    }

    public double percentile(double percentile) {
        return Percentiles.percentile(delaysMillis, percentile);
    }

    public double averageMillis() {
        return Percentiles.average(delaysMillis);
    }

    public double maxMillis() {
        return Percentiles.max(delaysMillis);
    }

    public double[] valuesMillis() {
        return Arrays.copyOf(delaysMillis, delaysMillis.length);
    }
}
