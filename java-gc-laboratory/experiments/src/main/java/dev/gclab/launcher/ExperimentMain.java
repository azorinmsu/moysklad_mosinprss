package dev.gclab.launcher;

import dev.gclab.allocopt.AllocationMeter;
import dev.gclab.category.CategoryTreeFactory;
import dev.gclab.category.RecursiveCategoryTraversal;
import dev.gclab.data.ProductFactory;
import dev.gclab.domain.Category;
import dev.gclab.escape.Point;
import dev.gclab.gc.CollectorCatalog;
import dev.gclab.monitor.PauseMonitor;
import dev.gclab.nativemem.ClassLoaderLeakSimulator;
import dev.gclab.nativemem.DirectBufferHolder;
import dev.gclab.nativemem.MemoryBeans;
import dev.gclab.nativemem.NativeMemoryReport;
import dev.gclab.report.NaiveReportService;
import dev.gclab.report.OptimizedReportGenerator;
import dev.gclab.report.ReportSummary;
import dev.gclab.context.DynamicThreadLocalContext;
import dev.gclab.context.ThreadLocalInspector;
import dev.gclab.support.ExperimentResult;
import dev.gclab.support.ExperimentStatus;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.lang.ref.PhantomReference;
import java.lang.ref.Reference;
import java.lang.ref.ReferenceQueue;
import java.lang.ref.SoftReference;
import java.lang.ref.WeakReference;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Entry point for isolated JVM experiments. Prints one {@code EXPERIMENT_JSON} line.
 */
public final class ExperimentMain {
    private static volatile Object sink;
    private static volatile long sinkLong;

    private ExperimentMain() {
    }

    public static void main(String[] args) {
        if (args.length == 0) {
            ExperimentResult result = base("usage");
            result.setStatus(ExperimentStatus.FAIL);
            result.note("missing command");
            ResultEmitter.emit(result);
            System.exit(2);
        }
        try {
            ExperimentResult result = dispatch(args);
            ResultEmitter.emit(result);
            System.exit(result.getStatus() == ExperimentStatus.FAIL ? 1 : 0);
        } catch (OutOfMemoryError error) {
            ResultEmitter.emitOutOfMemory();
            System.exit(0);
        } catch (Throwable throwable) {
            ExperimentResult result = base(args[0]);
            result.setStatus(ExperimentStatus.FAIL);
            result.note(throwable.getClass().getName() + ": " + throwable.getMessage());
            ResultEmitter.emit(result);
            System.exit(1);
        }
    }

    private static ExperimentResult dispatch(String[] args) throws Exception {
        return switch (args[0]) {
            case "gc-probe" -> gcProbe();
            case "soft-refs" -> softRefs(args);
            case "weak-refs" -> weakRefs();
            case "phantom-refs" -> phantomRefs();
            case "promote" -> promote();
            case "heap-probe" -> heapProbe();
            case "heap-expand" -> heapExpand();
            case "heap-oom" -> heapOom(Integer.parseInt(args[1]));
            case "report-optimized" -> reportOptimized(Integer.parseInt(args[1]));
            case "humongous" -> humongous();
            case "stack" -> stack(Integer.parseInt(args[1]));
            case "stack-depth" -> stackDepth();
            case "escape" -> escape();
            case "threads" -> threads(args[1], Integer.parseInt(args[2]));
            case "direct-oom" -> directOom();
            case "metaspace" -> metaspace(Integer.parseInt(args[1]));
            case "unload" -> unload(Integer.parseInt(args[1]));
            case "nmt" -> nmt();
            case "pause-pressure" -> pausePressure();
            case "threadlocal-stale" -> threadLocalStale();
            default -> {
                ExperimentResult unknown = base(args[0]);
                unknown.setStatus(ExperimentStatus.FAIL);
                unknown.note("unknown command");
                yield unknown;
            }
        };
    }

    private static ExperimentResult base(String experimentId) {
        ExperimentResult result = new ExperimentResult();
        result.setExperimentId(experimentId);
        result.setJvmArguments(ManagementFactory.getRuntimeMXBean().getInputArguments());
        return result;
    }

    private static ExperimentResult gcProbe() {
        ExperimentResult result = base("gc-probe");
        List<String> names = ManagementFactory.getGarbageCollectorMXBeans().stream()
                .map(GarbageCollectorMXBean::getName)
                .toList();
        result.metric("collectors", String.join(",", names));
        boolean recognized = CollectorCatalog.SUPPORTED.stream()
                .anyMatch(collector -> collector.beanNameMarkers().stream().allMatch(names::contains));
        result.setStatus(recognized ? ExperimentStatus.PASS : ExperimentStatus.UNSUPPORTED);
        result.setGarbageCollector(names.toString());
        if (!recognized) {
            result.note("JVM did not report a known collector bean set");
        }
        return result;
    }

    private static ExperimentResult softRefs(String[] args) {
        String mode = args.length > 1 ? args[1] : "high";
        ExperimentResult result = base("soft-refs-" + mode);
        List<SoftReference<byte[]>> references = new ArrayList<>();
        int created = 0;
        long deadline = System.nanoTime() + Duration.ofSeconds(4).toNanos();
        try {
            if ("low".equals(mode)) {
                for (int i = 0; i < 8; i++) {
                    references.add(new SoftReference<>(new byte[32 * 1024]));
                    created++;
                }
                for (int i = 0; i < 20; i++) {
                    byte[] garbage = new byte[64 * 1024];
                    garbage[0] = 1;
                }
            } else {
                while (created < 4_000 && System.nanoTime() < deadline) {
                    references.add(new SoftReference<>(new byte[512 * 1024]));
                    created++;
                }
            }
        } catch (OutOfMemoryError error) {
            result.note("OutOfMemoryError");
            result.metric("oom", true);
        }
        int cleared = 0;
        int survived = 0;
        for (SoftReference<byte[]> reference : references) {
            if (reference.get() == null) {
                cleared++;
            } else {
                survived++;
            }
        }
        result.metric("created", created);
        result.metric("cleared", cleared);
        result.metric("survived", survived);
        if (created == 0) {
            result.setStatus(ExperimentStatus.FAIL);
        } else if ("high".equals(mode) && cleared == 0) {
            result.setStatus(ExperimentStatus.INCONCLUSIVE);
            result.note("no soft reference was cleared; this is not evidence that soft references survive pressure");
        } else {
            result.setStatus(ExperimentStatus.PASS);
        }
        Reference.reachabilityFence(references);
        return result;
    }

    private static ExperimentResult weakRefs() {
        ExperimentResult result = base("weak-refs");
        ReferenceQueue<byte[]> queue = new ReferenceQueue<>();
        byte[] data = new byte[256];
        WeakReference<byte[]> weak = new WeakReference<>(data, queue);
        result.metric("heldWhileStrong", weak.get() != null);
        data = null;
        long deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        boolean cleared = false;
        while (System.nanoTime() < deadline) {
            byte[] garbage = new byte[256 * 1024];
            garbage[0] = 1;
            if (weak.get() == null || queue.poll() != null) {
                cleared = true;
                break;
            }
        }
        result.metric("cleared", cleared);
        result.setStatus(cleared ? ExperimentStatus.PASS : ExperimentStatus.INCONCLUSIVE);
        if (!cleared) {
            result.note("GC did not clear the weak reference within 5s");
        }
        Reference.reachabilityFence(weak);
        return result;
    }

    private static ExperimentResult phantomRefs() {
        ExperimentResult result = base("phantom-refs");
        ReferenceQueue<byte[]> queue = new ReferenceQueue<>();
        byte[] data = new byte[256];
        PhantomReference<byte[]> phantom = new PhantomReference<>(data, queue);
        result.metric("getIsNull", phantom.get() == null);
        data = null;
        long deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        boolean enqueued = false;
        while (System.nanoTime() < deadline) {
            byte[] garbage = new byte[256 * 1024];
            garbage[0] = 1;
            if (queue.poll() != null) {
                enqueued = true;
                break;
            }
        }
        result.metric("enqueued", enqueued);
        if (!Boolean.TRUE.equals(result.getMetrics().get("getIsNull"))) {
            result.setStatus(ExperimentStatus.FAIL);
        } else {
            result.setStatus(enqueued ? ExperimentStatus.PASS : ExperimentStatus.INCONCLUSIVE);
        }
        if (!enqueued) {
            result.note("phantom reference was not enqueued within 5s");
        }
        Reference.reachabilityFence(phantom);
        return result;
    }

    private static ExperimentResult promote() {
        ExperimentResult result = base("promote");
        List<byte[]> live = new ArrayList<>();
        for (int round = 0; round < 40; round++) {
            for (int i = 0; i < 30; i++) {
                byte[] chunk = new byte[64 * 1024];
                chunk[0] = (byte) round;
                if (i == 0) {
                    live.add(chunk);
                }
            }
        }
        result.metric("liveChunks", live.size());
        result.setStatus(ExperimentStatus.PASS);
        Reference.reachabilityFence(live);
        return result;
    }

    private static ExperimentResult heapProbe() {
        ExperimentResult result = base("heap-probe");
        result.metric("heapUsed", MemoryBeans.heapUsed());
        result.metric("heapCommitted", MemoryBeans.heapCommitted());
        result.metric("heapMax", MemoryBeans.heapMax());
        result.setStatus(MemoryBeans.heapMax() > 0 ? ExperimentStatus.PASS : ExperimentStatus.FAIL);
        return result;
    }

    private static ExperimentResult heapExpand() {
        ExperimentResult result = base("heap-expand");
        long before = MemoryBeans.heapCommitted();
        List<byte[]> live = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            live.add(new byte[1024 * 1024]);
        }
        long after = MemoryBeans.heapCommitted();
        result.metric("committedBefore", before);
        result.metric("committedAfter", after);
        result.metric("expanded", after > before);
        result.setStatus(after > before ? ExperimentStatus.PASS : ExperimentStatus.INCONCLUSIVE);
        if (after <= before) {
            result.note("heap committed did not grow; Xms may already cover the live set");
        }
        Reference.reachabilityFence(live);
        return result;
    }

    private static ExperimentResult heapOom(int orders) {
        ExperimentResult result = base("heap-oom");
        try {
            ReportSummary summary = new NaiveReportService(new ProductFactory(7, 512)).generate(orders);
            result.metric("oom", false);
            result.metric("orders", summary.orderCount());
            result.metric("checksum", summary.checksum());
            result.setStatus(ExperimentStatus.PASS);
        } catch (OutOfMemoryError error) {
            result.metric("oom", true);
            result.setStatus(ExperimentStatus.PASS);
            result.note("OutOfMemoryError");
        }
        return result;
    }

    private static ExperimentResult reportOptimized(int orders) {
        ExperimentResult result = base("report-optimized");
        try {
            ReportSummary summary = new OptimizedReportGenerator(new ProductFactory(7, 128)).generate(orders);
            result.metric("oom", false);
            result.metric("orders", summary.orderCount());
            result.metric("checksum", summary.checksum());
            result.metric("total", summary.totalAmount().toPlainString());
            result.setStatus(ExperimentStatus.PASS);
        } catch (UnsupportedOperationException exception) {
            result.setStatus(ExperimentStatus.FAIL);
            result.note(exception.getMessage());
        } catch (OutOfMemoryError error) {
            result.metric("oom", true);
            result.setStatus(ExperimentStatus.FAIL);
            result.note("OutOfMemoryError");
        }
        return result;
    }

    private static ExperimentResult humongous() {
        ExperimentResult result = base("humongous");
        byte[] humongous = new byte[900_000];
        humongous[0] = 9;
        sink = humongous;
        for (int i = 0; i < 80; i++) {
            byte[] garbage = new byte[128 * 1024];
            garbage[0] = 1;
        }
        result.metric("touched", humongous[0]);
        result.setStatus(ExperimentStatus.PASS);
        Reference.reachabilityFence(humongous);
        return result;
    }

    private static ExperimentResult stack(int depth) {
        ExperimentResult result = base("stack");
        Category root = CategoryTreeFactory.chain(depth);
        try {
            int count = new RecursiveCategoryTraversal().count(root);
            result.metric("count", count);
            result.metric("stackOverflow", false);
            result.setStatus(ExperimentStatus.PASS);
        } catch (StackOverflowError error) {
            result.metric("stackOverflow", true);
            result.setStatus(ExperimentStatus.PASS);
            result.note("StackOverflowError");
        }
        return result;
    }

    private static ExperimentResult stackDepth() {
        ExperimentResult result = base("stack-depth");
        int best = 0;
        for (int depth = 1_000; depth <= 30_000; depth += 1_000) {
            if (!recursionSucceeds(depth)) {
                break;
            }
            best = depth;
        }
        result.metric("maxDepth", best);
        result.setStatus(best > 0 ? ExperimentStatus.PASS : ExperimentStatus.INCONCLUSIVE);
        return result;
    }

    private static boolean recursionSucceeds(int depth) {
        AtomicInteger count = new AtomicInteger(-1);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Thread thread = new Thread(() -> {
            try {
                count.set(new RecursiveCategoryTraversal().count(CategoryTreeFactory.chain(depth)));
            } catch (StackOverflowError error) {
                failure.set(error);
            }
        }, "recursion-probe");
        thread.start();
        try {
            thread.join(5_000);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return false;
        }
        return failure.get() == null && count.get() == depth;
    }

    private static ExperimentResult escape() {
        ExperimentResult result = base("escape");
        for (int i = 0; i < 20_000; i++) {
            Point point = new Point(i, i + 1);
            sinkLong += point.sum();
            sink = new Point(i, 1);
        }
        long nonEscaping = AllocationMeter.measure(() -> {
            long sum = 0;
            for (int i = 0; i < 100_000; i++) {
                Point point = new Point(i, i + 1);
                sum += point.sum();
            }
            sinkLong = sum;
        });
        long escaping = AllocationMeter.measure(() -> {
            Point last = null;
            for (int i = 0; i < 100_000; i++) {
                last = new Point(i, i + 1);
            }
            sink = last;
        });
        result.metric("nonEscapingBytes", nonEscaping);
        result.metric("escapingBytes", escaping);
        result.setStatus(nonEscaping >= 0 && escaping >= 0 ? ExperimentStatus.PASS : ExperimentStatus.UNSUPPORTED);
        return result;
    }

    private static ExperimentResult threads(String kind, int count) throws InterruptedException {
        ExperimentResult result = base("threads-" + kind);
        long before = MemoryBeans.rssKilobytes();
        List<Thread> started = new ArrayList<>();
        if ("virtual".equals(kind)) {
            for (int i = 0; i < count; i++) {
                Thread thread = Thread.ofVirtual().start(() -> {
                    try {
                        Thread.sleep(2_000);
                    } catch (InterruptedException exception) {
                        Thread.currentThread().interrupt();
                    }
                });
                started.add(thread);
            }
        } else {
            for (int i = 0; i < count; i++) {
                Thread thread = new Thread(() -> {
                    try {
                        Thread.sleep(2_000);
                    } catch (InterruptedException exception) {
                        Thread.currentThread().interrupt();
                    }
                }, "platform-" + i);
                thread.start();
                started.add(thread);
            }
        }
        Thread.sleep(200);
        long after = MemoryBeans.rssKilobytes();
        result.metric("threads", started.size());
        result.metric("rssBeforeKb", before);
        result.metric("rssAfterKb", after);
        if (before < 0 || after < 0) {
            result.unavailable("rssDeltaKb");
            result.setStatus(ExperimentStatus.UNSUPPORTED);
            result.note("VmRSS is unavailable on this operating system");
        } else {
            result.metric("rssDeltaKb", after - before);
            result.setStatus(ExperimentStatus.PASS);
        }
        for (Thread thread : started) {
            thread.interrupt();
        }
        Reference.reachabilityFence(started);
        return result;
    }

    private static ExperimentResult directOom() {
        ExperimentResult result = base("direct-oom");
        DirectBufferHolder holder = new DirectBufferHolder();
        try {
            holder.allocate(64, 1024 * 1024);
            result.metric("oom", false);
            result.metric("retained", holder.retainedBuffers());
        } catch (OutOfMemoryError error) {
            result.metric("oom", true);
            result.metric("retained", holder.retainedBuffers());
            result.note(error.getMessage());
        }
        result.setStatus(ExperimentStatus.PASS);
        return result;
    }

    private static ExperimentResult metaspace(int count) {
        ExperimentResult result = base("metaspace");
        ClassLoaderLeakSimulator simulator = new ClassLoaderLeakSimulator();
        try {
            int loaded = simulator.load(count);
            result.metric("loaded", loaded);
            result.metric("oom", false);
        } catch (OutOfMemoryError error) {
            result.metric("loaded", simulator.retainedLoaders());
            result.metric("oom", true);
            result.note(error.getMessage());
        }
        result.setStatus(ExperimentStatus.PASS);
        return result;
    }

    private static ExperimentResult unload(int count) {
        ExperimentResult result = base("unload");
        java.lang.management.ClassLoadingMXBean bean = ManagementFactory.getClassLoadingMXBean();
        long before = bean.getUnloadedClassCount();
        ClassLoaderLeakSimulator simulator = new ClassLoaderLeakSimulator();
        simulator.loadWithoutRetaining(count);
        for (int attempt = 0; attempt < 5; attempt++) {
            System.gc();
            try {
                Thread.sleep(50);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        long unloaded = bean.getUnloadedClassCount() - before;
        result.metric("unloaded", unloaded);
        if (unloaded > 0) {
            result.setStatus(ExperimentStatus.PASS);
        } else {
            result.setStatus(ExperimentStatus.INCONCLUSIVE);
            result.note("class unloading was not observed; System.gc() is not a guarantee");
        }
        return result;
    }

    private static ExperimentResult nmt() {
        ExperimentResult result = base("nmt");
        if (!NativeMemoryReport.trackingEnabled()) {
            result.setStatus(ExperimentStatus.UNSUPPORTED);
            result.note("start the JVM with -XX:NativeMemoryTracking=summary or detail");
            result.unavailable("nativeSummary");
            return result;
        }
        String baseline = NativeMemoryReport.nativeMemoryBaseline();
        byte[] heap = new byte[1_000_000];
        ByteBuffer direct = ByteBuffer.allocateDirect(512 * 1024);
        direct.put(0, (byte) 1);
        String diff = NativeMemoryReport.nativeMemoryDiff();
        result.metric("baselineTaken", baseline != null && baseline.contains("Baseline"));
        result.metric("diffPresent", diff != null && diff.contains("Total"));
        result.setStatus(Boolean.TRUE.equals(result.getMetrics().get("diffPresent"))
                ? ExperimentStatus.PASS
                : ExperimentStatus.FAIL);
        Reference.reachabilityFence(heap);
        Reference.reachabilityFence(direct);
        return result;
    }

    private static ExperimentResult threadLocalStale() {
        ExperimentResult result = base("threadlocal-stale");
        int before = ThreadLocalInspector.entryCount(Thread.currentThread());
        if (before < 0) {
            result.setStatus(ExperimentStatus.UNSUPPORTED);
            result.note("ThreadLocalMap is not accessible. Add --add-opens java.base/java.lang=ALL-UNNAMED");
            result.unavailable("entries");
            return result;
        }
        DynamicThreadLocalContext context = new DynamicThreadLocalContext(128);
        for (int i = 0; i < 80; i++) {
            context.handle("dyn-" + i);
        }
        int after = ThreadLocalInspector.entryCount(Thread.currentThread());
        result.metric("before", before);
        result.metric("after", after);
        result.setStatus(after > before + 20 ? ExperimentStatus.PASS : ExperimentStatus.INCONCLUSIVE);
        if (result.getStatus() == ExperimentStatus.INCONCLUSIVE) {
            result.note("stale ThreadLocal entries were not visible in this run");
        }
        return result;
    }

    private static ExperimentResult pausePressure() throws Exception {
        ExperimentResult result = base("pause-pressure");
        try (PauseMonitor monitor = new PauseMonitor()) {
            monitor.start();
            long deadline = System.nanoTime() + Duration.ofSeconds(2).toNanos();
            long allocated = 0;
            while (System.nanoTime() < deadline) {
                byte[] garbage = new byte[128 * 1024];
                garbage[0] = 1;
                allocated += garbage.length;
            }
            result.metric("allocatedBytes", allocated);
            result.metric("pauseSamples", monitor.samples().size());
        }
        long pauses = ManagementFactory.getGarbageCollectorMXBeans().stream()
                .mapToLong(GarbageCollectorMXBean::getCollectionCount)
                .filter(count -> count >= 0)
                .sum();
        result.metric("gcCount", pauses);
        result.setStatus(ExperimentStatus.PASS);
        return result;
    }
}
