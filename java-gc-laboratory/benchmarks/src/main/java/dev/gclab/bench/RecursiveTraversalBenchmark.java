package dev.gclab.bench;

import dev.gclab.category.CategoryTreeFactory;
import dev.gclab.category.RecursiveCategoryTraversal;
import dev.gclab.domain.Category;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import org.openjdk.jmh.infra.Blackhole;

/** Baseline recursive traversal. The iterative benchmark is added by the task 6 solution. */
@State(Scope.Thread)
@Fork(1)
@Warmup(iterations = 2, time = 1)
@Measurement(iterations = 3, time = 1)
public class RecursiveTraversalBenchmark {
    private Category root;

    @Setup
    public void setup() {
        root = CategoryTreeFactory.chain(500);
    }

    @Benchmark
    public void recursiveChain(Blackhole blackhole) {
        blackhole.consume(new RecursiveCategoryTraversal().count(root));
    }
}
