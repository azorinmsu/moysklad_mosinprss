package dev.gclab.bench;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import org.openjdk.jmh.infra.Blackhole;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@BenchmarkMode({Mode.AverageTime, Mode.Throughput})
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@State(Scope.Thread)
@Fork(1)
@Warmup(iterations = 2, time = 1)
@Measurement(iterations = 3, time = 1)
public class BoxingBenchmark {
    @Benchmark
    public void boxed(Blackhole blackhole) {
        List<Integer> values = new ArrayList<>();
        for (int i = 0; i < 128; i++) {
            values.add(Integer.valueOf(i));
        }
        blackhole.consume(values);
    }

    @Benchmark
    public void primitive(Blackhole blackhole) {
        int sum = 0;
        for (int i = 0; i < 128; i++) {
            sum += i;
        }
        blackhole.consume(sum);
    }
}
