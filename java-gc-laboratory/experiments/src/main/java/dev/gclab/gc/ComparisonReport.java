package dev.gclab.gc;

import dev.gclab.support.ExperimentResult;

import java.util.List;

/** Renders measured values. Missing metrics stay blank instead of becoming zero. */
public final class ComparisonReport {
    private ComparisonReport() {
    }

    public static String render(List<ExperimentResult> results) {
        StringBuilder report = new StringBuilder();
        report.append("| collector | status | throughput | gcPauseP99Ms |\n");
        report.append("|---|---|---:|---:|\n");
        for (ExperimentResult result : results) {
            report.append("| ")
                    .append(result.getGarbageCollector())
                    .append(" | ")
                    .append(result.getStatus())
                    .append(" | ")
                    .append(format(result.metricAsDouble("throughput")))
                    .append(" | ")
                    .append(format(result.metricAsDouble("gcPauseP99Ms")))
                    .append(" |\n");
        }
        report.append("\nDo not rank collectors from a single run. Compare the full profile on the same machine.\n");
        return report.toString();
    }

    private static String format(Double value) {
        return value == null ? "n/a" : Double.toString(value);
    }
}
