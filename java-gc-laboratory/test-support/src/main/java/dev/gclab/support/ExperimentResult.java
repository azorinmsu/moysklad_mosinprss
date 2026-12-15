package dev.gclab.support;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Machine-readable experiment payload. Absent measurements are {@code null}
 * and listed in {@link #unavailableMetrics}; they are never replaced with zero.
 */
@JsonInclude(JsonInclude.Include.ALWAYS)
public final class ExperimentResult {
    private String taskId;
    private String experimentId;
    private ExperimentStatus status = ExperimentStatus.FAIL;
    private String garbageCollector;
    private Instant startedAt;
    private Instant finishedAt;
    private List<String> jvmArguments = new ArrayList<>();
    private Map<String, Object> metrics = new LinkedHashMap<>();
    private List<String> unavailableMetrics = new ArrayList<>();
    private List<String> notes = new ArrayList<>();
    private Integer exitCode;
    private boolean timedOut;

    public ExperimentResult() {
    }

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }

    public String getExperimentId() {
        return experimentId;
    }

    public void setExperimentId(String experimentId) {
        this.experimentId = experimentId;
    }

    public ExperimentStatus getStatus() {
        return status;
    }

    public void setStatus(ExperimentStatus status) {
        this.status = status;
    }

    public String getGarbageCollector() {
        return garbageCollector;
    }

    public void setGarbageCollector(String garbageCollector) {
        this.garbageCollector = garbageCollector;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public void setFinishedAt(Instant finishedAt) {
        this.finishedAt = finishedAt;
    }

    public List<String> getJvmArguments() {
        return jvmArguments;
    }

    public void setJvmArguments(List<String> jvmArguments) {
        this.jvmArguments = jvmArguments;
    }

    public Map<String, Object> getMetrics() {
        return metrics;
    }

    public void setMetrics(Map<String, Object> metrics) {
        this.metrics = metrics;
    }

    public List<String> getUnavailableMetrics() {
        return unavailableMetrics;
    }

    public void setUnavailableMetrics(List<String> unavailableMetrics) {
        this.unavailableMetrics = unavailableMetrics;
    }

    public List<String> getNotes() {
        return notes;
    }

    public void setNotes(List<String> notes) {
        this.notes = notes;
    }

    public Integer getExitCode() {
        return exitCode;
    }

    public void setExitCode(Integer exitCode) {
        this.exitCode = exitCode;
    }

    public boolean isTimedOut() {
        return timedOut;
    }

    public void setTimedOut(boolean timedOut) {
        this.timedOut = timedOut;
    }

    public ExperimentResult metric(String name, Object value) {
        if (value == null) {
            unavailable(name);
        } else {
            metrics.put(name, value);
        }
        return this;
    }

    public ExperimentResult unavailable(String name) {
        metrics.put(name, null);
        if (!unavailableMetrics.contains(name)) {
            unavailableMetrics.add(name);
        }
        return this;
    }

    public ExperimentResult note(String note) {
        notes.add(note);
        return this;
    }

    public Double metricAsDouble(String name) {
        Object value = metrics.get(name);
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        if (value instanceof Boolean flag) {
            return flag ? 1.0 : 0.0;
        }
        return Double.valueOf(value.toString());
    }
}
