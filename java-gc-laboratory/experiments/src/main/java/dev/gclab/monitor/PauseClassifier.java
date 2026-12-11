package dev.gclab.monitor;

import dev.gclab.gc.GcEvent;
import dev.gclab.gc.SafepointEvent;

import java.util.List;

public final class PauseClassifier {
    private PauseClassifier() {
    }

    public static DelayCause classify(
            long delayStartNanos,
            long delayEndNanos,
            List<GcEvent> gcEvents,
            List<SafepointEvent> safepoints
    ) {
        boolean gcPause = gcEvents.stream()
                .filter(GcEvent::isPause)
                .anyMatch(event -> overlaps(delayStartNanos, delayEndNanos, event.startUptimeNanos(), event.endUptimeNanos()));
        if (gcPause) {
            return DelayCause.GC_PAUSE;
        }
        boolean safepoint = safepoints.stream()
                .anyMatch(event -> overlaps(delayStartNanos, delayEndNanos, event.atSafepointStartNanos(), event.atSafepointEndNanos()));
        if (safepoint) {
            return DelayCause.SAFEPOINT;
        }
        boolean concurrentOnly = gcEvents.stream()
                .filter(GcEvent::isConcurrent)
                .anyMatch(event -> overlaps(delayStartNanos, delayEndNanos, event.startUptimeNanos(), event.endUptimeNanos()));
        if (concurrentOnly) {
            return DelayCause.CONCURRENT_GC;
        }
        return DelayCause.APPLICATION_OR_SCHEDULER;
    }

    private static boolean overlaps(long aStart, long aEnd, long bStart, long bEnd) {
        return aStart < bEnd && bStart < aEnd;
    }
}
