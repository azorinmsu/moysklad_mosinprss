package dev.gclab.support;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Starts an isolated JVM for experiments that must not disturb the Maven process.
 * OutOfMemoryError scenarios belong here, never in the parent JVM.
 */
public final class ForkedJvmRunner {
    public static final String JSON_PREFIX = "EXPERIMENT_JSON ";

    public ForkedJvmResult run(ForkedJvmRequest request) throws IOException, InterruptedException {
        if (request.mainClass() == null || request.mainClass().isBlank()) {
            throw new IllegalArgumentException("mainClass is required");
        }
        if (request.outputDirectory() == null) {
            throw new IllegalArgumentException("outputDirectory is required");
        }
        Path output = request.outputDirectory();
        Files.createDirectories(output);
        Path stdoutPath = output.resolve("stdout.log");
        Path stderrPath = output.resolve("stderr.log");
        Path gcLog = output.resolve("gc.log");
        Path jfr = output.resolve("recording.jfr");
        Path heapDump = output.resolve("heap.hprof");

        List<String> command = new ArrayList<>();
        command.add(resolveJava(request.javaExecutable()));
        command.addAll(request.jvmArguments());
        if (request.gcLog() && request.jvmArguments().stream().noneMatch(arg -> arg.startsWith("-Xlog:gc"))) {
            command.add("-Xlog:gc*,gc+age=trace,gc+ref=debug,safepoint:file="
                    + gcLog.toAbsolutePath()
                    + ":time,uptime,level,tags:filecount=1,filesize=5M");
        }
        if (request.jfr()) {
            command.add("-XX:StartFlightRecording=filename="
                    + jfr.toAbsolutePath()
                    + ",dumponexit=true,settings=profile");
        }
        if (request.heapDumpOnOutOfMemory()) {
            command.add("-XX:+HeapDumpOnOutOfMemoryError");
            command.add("-XX:HeapDumpPath=" + heapDump.toAbsolutePath());
        }
        if (request.classpath() != null && !request.classpath().isBlank()) {
            command.add("-cp");
            command.add(request.classpath());
        }
        command.add(request.mainClass());
        command.addAll(request.applicationArguments());

        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(output.toFile());
        builder.redirectOutput(stdoutPath.toFile());
        builder.redirectError(stderrPath.toFile());
        builder.environment().putAll(request.environment());

        Instant started = Instant.now();
        Process process = builder.start();
        boolean timedOut = false;
        boolean destroyed = false;
        try {
            boolean finished = process.waitFor(request.timeout().toMillis(), TimeUnit.MILLISECONDS);
            if (!finished) {
                timedOut = true;
                destroyed = destroyProcess(process);
            }
        } finally {
            if (process.isAlive()) {
                destroyed = destroyProcess(process) || destroyed;
                timedOut = true;
            }
        }
        Duration elapsed = Duration.between(started, Instant.now());
        int exitCode = process.isAlive() ? -1 : process.exitValue();

        TruncatedText stdout = readLimited(stdoutPath, request.maxLogBytes());
        TruncatedText stderr = readLimited(stderrPath, request.maxLogBytes());
        ExperimentResult parsed = parseExperiment(stdout.text());
        if (parsed != null) {
            parsed.setExitCode(exitCode);
            parsed.setTimedOut(timedOut);
            if (parsed.getStartedAt() == null) {
                parsed.setStartedAt(started);
            }
            if (parsed.getFinishedAt() == null) {
                parsed.setFinishedAt(Instant.now());
            }
        }
        return new ForkedJvmResult(
                exitCode,
                timedOut,
                destroyed,
                stdout.truncated() || stderr.truncated(),
                stdout.text(),
                stderr.text(),
                stdoutPath,
                stderrPath,
                Files.exists(gcLog) ? gcLog : null,
                Files.exists(jfr) ? jfr : null,
                Files.exists(heapDump) ? heapDump : null,
                elapsed,
                parsed);
    }

    static String resolveJava(String configured) {
        if (configured != null && !configured.isBlank()) {
            return configured;
        }
        return Path.of(System.getProperty("java.home"), "bin", "java").toString();
    }

    private static boolean destroyProcess(Process process) throws InterruptedException {
        process.descendants().forEach(handle -> handle.destroy());
        process.destroy();
        if (process.waitFor(2, TimeUnit.SECONDS)) {
            return true;
        }
        process.descendants().forEach(handle -> handle.destroyForcibly());
        process.destroyForcibly();
        process.waitFor(2, TimeUnit.SECONDS);
        return true;
    }

    static ExperimentResult parseExperiment(String stdout) {
        if (stdout == null || stdout.isBlank()) {
            return null;
        }
        String json = null;
        for (String line : stdout.split("\\R")) {
            if (line.startsWith(JSON_PREFIX)) {
                json = line.substring(JSON_PREFIX.length()).trim();
            }
        }
        if (json == null) {
            return null;
        }
        return Jsons.read(json, ExperimentResult.class);
    }

    private static TruncatedText readLimited(Path path, long maxBytes) throws IOException {
        if (!Files.exists(path)) {
            return new TruncatedText("", false);
        }
        long size = Files.size(path);
        boolean truncated = size > maxBytes;
        int toRead = (int) Math.min(size, maxBytes);
        try (InputStream input = Files.newInputStream(path)) {
            byte[] buffer = input.readNBytes(toRead);
            return new TruncatedText(new String(buffer, StandardCharsets.UTF_8), truncated);
        }
    }

    private record TruncatedText(String text, boolean truncated) {
    }
}
