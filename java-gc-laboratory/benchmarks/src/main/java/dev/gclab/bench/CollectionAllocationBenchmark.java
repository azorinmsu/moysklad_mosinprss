package dev.gclab.bench;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import org.openjdk.jmh.infra.Blackhole;

import java.util.ArrayList;
import java.util.List;

@State(Scope.Thread)
@Fork(1)
@Warmup(iterations = 2, time = 1)
@Measurement(iterations = 3, time = 1)
public class CollectionAllocationBenchmark {
    @Benchmark
    public void copyThroughIntermediates(Blackhole blackhole) {
        List<Integer> source = new ArrayList<>();
        for (int i = 0; i < 64; i++) {
            source.add(i);
        }
        List<Integer> copy = new ArrayList<>(source);
        List<Integer> third = new ArrayList<>(copy);
        blackhole.consume(third);
    }

    @Benchmark
    public void singleList(Blackhole blackhole) {
        int[] values = new int[64];
        for (int i = 0; i < values.length; i++) {
            values[i] = i;
        }
        blackhole.consume(values);
    }
}
