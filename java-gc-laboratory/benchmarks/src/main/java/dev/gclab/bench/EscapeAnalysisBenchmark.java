package dev.gclab.bench;

import dev.gclab.escape.Point;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import org.openjdk.jmh.infra.Blackhole;

@State(Scope.Thread)
@Warmup(iterations = 2, time = 1)
@Measurement(iterations = 3, time = 1)
public class EscapeAnalysisBenchmark {
    @Benchmark
    @Fork(value = 1, jvmArgsAppend = "-XX:+DoEscapeAnalysis")
    public int nonEscaping() {
        int sum = 0;
        for (int i = 0; i < 64; i++) {
            Point point = new Point(i, i + 1);
            sum += point.sum();
        }
        return sum;
    }

    @Benchmark
    @Fork(value = 1, jvmArgsAppend = "-XX:-DoEscapeAnalysis")
    public int escaping(Blackhole blackhole) {
        Point point = null;
        for (int i = 0; i < 64; i++) {
            point = new Point(i, i + 1);
        }
        blackhole.consume(point);
        return point.sum();
    }
}
