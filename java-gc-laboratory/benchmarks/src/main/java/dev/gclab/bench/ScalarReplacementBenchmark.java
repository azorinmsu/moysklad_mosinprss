package dev.gclab.bench;

import dev.gclab.escape.Point;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

@State(Scope.Thread)
@Fork(value = 1, jvmArgsAppend = {"-XX:+DoEscapeAnalysis", "-XX:-EliminateAllocations"})
@Warmup(iterations = 2, time = 1)
@Measurement(iterations = 3, time = 1)
public class ScalarReplacementBenchmark {
    @Benchmark
    public int scalarCandidate() {
        int sum = 0;
        for (int i = 0; i < 32; i++) {
            Point point = new Point(i, 2);
            sum += point.x * point.y;
        }
        return sum;
    }
}
