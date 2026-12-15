package dev.gclab.bench;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import org.openjdk.jmh.infra.Blackhole;

import java.util.stream.IntStream;

@State(Scope.Thread)
@Fork(1)
@Warmup(iterations = 2, time = 1)
@Measurement(iterations = 3, time = 1)
public class StreamPipelineBenchmark {
    @Benchmark
    public void streamSum(Blackhole blackhole) {
        int sum = IntStream.range(0, 256).map(value -> value * 2).sum();
        blackhole.consume(sum);
    }

    @Benchmark
    public void loopSum(Blackhole blackhole) {
        int sum = 0;
        for (int value = 0; value < 256; value++) {
            sum += value * 2;
        }
        blackhole.consume(sum);
    }
}
