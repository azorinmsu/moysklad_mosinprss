package dev.gclab.support;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;

public record ForkedJvmResult(
        int exitCode,
        boolean timedOut,
        boolean destroyedForcibly,
        boolean logTruncated,
        String stdout,
        String stderr,
        Path stdoutPath,
        Path stderrPath,
        Path gcLog,
        Path jfr,
        Path heapDump,
        Duration elapsed,
        ExperimentResult experiment
) {
    public boolean exitedNormally() {
        return !timedOut && exitCode == 0;
    }

    public ExperimentStatus status() {
        if (experiment == null || experiment.getStatus() == null) {
            return ExperimentStatus.FAIL;
        }
        return experiment.getStatus();
    }

    public Double metric(String name) {
        if (experiment == null) {
            return null;
        }
        return experiment.metricAsDouble(name);
    }

    public String metricText(String name) {
        if (experiment == null) {
            return null;
        }
        Object value = experiment.getMetrics().get(name);
        return value == null ? null : value.toString();
    }

    public Map<String, Object> metrics() {
        if (experiment == null) {
            return Map.of();
        }
        return experiment.getMetrics();
    }
}
