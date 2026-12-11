package dev.gclab.bench;

import dev.gclab.allocopt.WholeFileProcessor;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.TearDown;
import org.openjdk.jmh.annotations.Warmup;
import org.openjdk.jmh.infra.Blackhole;

import java.nio.file.Files;
import java.nio.file.Path;

@State(Scope.Thread)
@Fork(1)
@Warmup(iterations = 1, time = 1)
@Measurement(iterations = 2, time = 1)
public class FileProcessingBenchmark {
    private Path file;
    private WholeFileProcessor processor;

    @Setup(Level.Trial)
    public void setup() throws Exception {
        file = Files.createTempFile("gclab-bench", ".bin");
        Files.write(file, new byte[64 * 1024]);
        processor = new WholeFileProcessor();
    }

    @TearDown(Level.Trial)
    public void tearDown() throws Exception {
        Files.deleteIfExists(file);
    }

    @Benchmark
    public void wholeFile(Blackhole blackhole) throws Exception {
        blackhole.consume(processor.checksum(file));
    }
}
