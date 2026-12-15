package dev.gclab.support;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ForkedJvmRequest {
    private String javaExecutable;
    private final List<String> jvmArguments = new ArrayList<>();
    private String mainClass;
    private final List<String> applicationArguments = new ArrayList<>();
    private String classpath;
    private Duration timeout = Duration.ofSeconds(60);
    private Path outputDirectory;
    private boolean gcLog = true;
    private boolean jfr;
    private boolean heapDumpOnOutOfMemory;
    private long maxLogBytes = 2_000_000L;
    private final Map<String, String> environment = new LinkedHashMap<>();

    public String javaExecutable() {
        return javaExecutable;
    }

    public ForkedJvmRequest javaExecutable(String javaExecutable) {
        this.javaExecutable = javaExecutable;
        return this;
    }

    public List<String> jvmArguments() {
        return jvmArguments;
    }

    public ForkedJvmRequest jvmArgument(String argument) {
        this.jvmArguments.add(argument);
        return this;
    }

    public ForkedJvmRequest jvmArguments(List<String> arguments) {
        this.jvmArguments.addAll(arguments);
        return this;
    }

    public String mainClass() {
        return mainClass;
    }

    public ForkedJvmRequest mainClass(String mainClass) {
        this.mainClass = mainClass;
        return this;
    }

    public List<String> applicationArguments() {
        return applicationArguments;
    }

    public ForkedJvmRequest applicationArgument(String argument) {
        this.applicationArguments.add(argument);
        return this;
    }

    public String classpath() {
        return classpath;
    }

    public ForkedJvmRequest classpath(String classpath) {
        this.classpath = classpath;
        return this;
    }

    public Duration timeout() {
        return timeout;
    }

    public ForkedJvmRequest timeout(Duration timeout) {
        this.timeout = timeout;
        return this;
    }

    public Path outputDirectory() {
        return outputDirectory;
    }

    public ForkedJvmRequest outputDirectory(Path outputDirectory) {
        this.outputDirectory = outputDirectory;
        return this;
    }

    public boolean gcLog() {
        return gcLog;
    }

    public ForkedJvmRequest gcLog(boolean gcLog) {
        this.gcLog = gcLog;
        return this;
    }

    public boolean jfr() {
        return jfr;
    }

    public ForkedJvmRequest jfr(boolean jfr) {
        this.jfr = jfr;
        return this;
    }

    public boolean heapDumpOnOutOfMemory() {
        return heapDumpOnOutOfMemory;
    }

    public ForkedJvmRequest heapDumpOnOutOfMemory(boolean heapDumpOnOutOfMemory) {
        this.heapDumpOnOutOfMemory = heapDumpOnOutOfMemory;
        return this;
    }

    public long maxLogBytes() {
        return maxLogBytes;
    }

    public ForkedJvmRequest maxLogBytes(long maxLogBytes) {
        this.maxLogBytes = maxLogBytes;
        return this;
    }

    public Map<String, String> environment() {
        return environment;
    }

    public ForkedJvmRequest environment(String key, String value) {
        this.environment.put(key, value);
        return this;
    }
}
