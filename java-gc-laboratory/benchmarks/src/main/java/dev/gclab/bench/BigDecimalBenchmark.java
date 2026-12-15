package dev.gclab.bench;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import org.openjdk.jmh.infra.Blackhole;

import java.math.BigDecimal;

@State(Scope.Thread)
@Fork(1)
@Warmup(iterations = 2, time = 1)
@Measurement(iterations = 3, time = 1)
public class BigDecimalBenchmark {
    private int salt;

    @Benchmark
    public void fromStrings(Blackhole blackhole) {
        int current = ++salt;
        BigDecimal value = new BigDecimal(Integer.toString(current));
        for (int i = 0; i < 16; i++) {
            value = value.add(new BigDecimal(Double.toString(i)));
        }
        blackhole.consume(value);
    }

    @Benchmark
    public void fromValueOf(Blackhole blackhole) {
        int current = ++salt;
        BigDecimal value = BigDecimal.valueOf(current);
        for (int i = 0; i < 16; i++) {
            value = value.add(BigDecimal.valueOf(i));
        }
        blackhole.consume(value);
    }
}
