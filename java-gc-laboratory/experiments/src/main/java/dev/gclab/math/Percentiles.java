package dev.gclab.math;

import java.util.Arrays;

public final class Percentiles {
    private Percentiles() {
    }

    public static double percentile(double[] values, double percentile) {
        if (values == null || values.length == 0) {
            throw new IllegalArgumentException("values must not be empty");
        }
        if (percentile < 0 || percentile > 100) {
            throw new IllegalArgumentException("percentile must be inside [0, 100]");
        }
        double[] sorted = Arrays.copyOf(values, values.length);
        Arrays.sort(sorted);
        if (sorted.length == 1 || percentile == 0) {
            return sorted[0];
        }
        double rank = (percentile / 100.0) * (sorted.length - 1);
        int low = (int) Math.floor(rank);
        int high = (int) Math.ceil(rank);
        if (low == high) {
            return sorted[low];
        }
        double weight = rank - low;
        return sorted[low] * (1.0 - weight) + sorted[high] * weight;
    }

    public static double average(double[] values) {
        if (values == null || values.length == 0) {
            throw new IllegalArgumentException("values must not be empty");
        }
        double sum = 0;
        for (double value : values) {
            sum += value;
        }
        return sum / values.length;
    }

    public static double max(double[] values) {
        if (values == null || values.length == 0) {
            throw new IllegalArgumentException("values must not be empty");
        }
        double max = values[0];
        for (double value : values) {
            max = Math.max(max, value);
        }
        return max;
    }
}
