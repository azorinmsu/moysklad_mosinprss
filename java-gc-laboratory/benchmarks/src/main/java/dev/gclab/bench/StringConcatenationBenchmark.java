package dev.gclab.bench;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import org.openjdk.jmh.infra.Blackhole;

@State(Scope.Thread)
@Fork(1)
@Warmup(iterations = 2, time = 1)
@Measurement(iterations = 3, time = 1)
public class StringConcatenationBenchmark {
    private int salt = 1;

    @Benchmark
    public void concatenation(Blackhole blackhole) {
        String value = "";
        int current = ++salt;
        for (int i = 0; i < 32; i++) {
            value = value + "sku" + current + ":" + i;
        }
        blackhole.consume(value);
    }

    @Benchmark
    public void builder(Blackhole blackhole) {
        StringBuilder value = new StringBuilder();
        int current = ++salt;
        for (int i = 0; i < 32; i++) {
            value.append("sku").append(current).append(':').append(i);
        }
        blackhole.consume(value.toString());
    }
}
