package dev.gclab.bench;

import dev.gclab.allocopt.InefficientOrderProcessor;
import dev.gclab.data.ProductFactory;
import dev.gclab.domain.Order;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import org.openjdk.jmh.infra.Blackhole;

import java.util.concurrent.TimeUnit;

@BenchmarkMode({Mode.Throughput, Mode.AverageTime, Mode.SampleTime})
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@State(Scope.Thread)
@Fork(value = 2, jvmArgsAppend = {"-Xms512m", "-Xmx512m", "-XX:+UseG1GC"})
@Warmup(iterations = 2, time = 1)
@Measurement(iterations = 3, time = 1)
public class OrderMappingBenchmark {
    private InefficientOrderProcessor processor;
    private Order order;
    private int cursor;

    @Setup
    public void setup() {
        processor = new InefficientOrderProcessor();
        order = new ProductFactory(99, 0).order(1, 3);
    }

    @Benchmark
    public void inefficientMapping(Blackhole blackhole) {
        cursor++;
        Order current = new Order(order.id() + cursor, order.sku(), order.quantity(), order.unitPrice());
        blackhole.consume(processor.process(current));
    }
}
