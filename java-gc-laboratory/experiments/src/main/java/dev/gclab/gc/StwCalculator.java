package dev.gclab.gc;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Stop-the-world ratio uses the union of pause intervals.
 * Concurrent GC phases are excluded. Overlapping GC and safepoint records are merged.
 */
public final class StwCalculator {
    public record Interval(long startNanos, long endNanos) {
    }

    private StwCalculator() {
    }

    public static List<Interval> pauseIntervals(List<GcEvent> events) {
        List<Interval> intervals = new ArrayList<>();
        for (GcEvent event : events) {
            if (event.isPause() && event.durationNanos() > 0) {
                intervals.add(new Interval(event.startUptimeNanos(), event.endUptimeNanos()));
            }
        }
        return intervals;
    }

    public static List<Interval> safepointIntervals(List<SafepointEvent> events) {
        List<Interval> intervals = new ArrayList<>();
        for (SafepointEvent event : events) {
            if (event.atSafepointNanos() > 0) {
                intervals.add(new Interval(event.atSafepointStartNanos(), event.atSafepointEndNanos()));
            }
        }
        return intervals;
    }

    public static long unionNanos(List<Interval> intervals) {
        List<Interval> sorted = intervals.stream()
                .filter(interval -> interval.endNanos() > interval.startNanos())
                .sorted(Comparator.comparingLong(Interval::startNanos))
                .toList();
        if (sorted.isEmpty()) {
            return 0;
        }
        long total = 0;
        long start = sorted.get(0).startNanos();
        long end = sorted.get(0).endNanos();
        for (int i = 1; i < sorted.size(); i++) {
            Interval next = sorted.get(i);
            if (next.startNanos() <= end) {
                end = Math.max(end, next.endNanos());
            } else {
                total += end - start;
                start = next.startNanos();
                end = next.endNanos();
            }
        }
        total += end - start;
        return total;
    }

    public static Double ratio(List<GcEvent> gcEvents, List<SafepointEvent> safepoints, long windowNanos) {
        if (windowNanos <= 0) {
            return null;
        }
        List<Interval> intervals = new ArrayList<>();
        intervals.addAll(pauseIntervals(gcEvents));
        intervals.addAll(safepointIntervals(safepoints));
        return unionNanos(intervals) / (double) windowNanos;
    }
}
