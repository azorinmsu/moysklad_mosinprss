package dev.gclab.allocopt;

import com.sun.management.ThreadMXBean;

import java.lang.management.ManagementFactory;

public final class AllocationMeter {
    private AllocationMeter() {
    }

    public static long measure(Runnable workload) {
        ThreadMXBean bean = (ThreadMXBean) ManagementFactory.getThreadMXBean();
        if (!bean.isThreadAllocatedMemorySupported()) {
            return -1;
        }
        bean.setThreadAllocatedMemoryEnabled(true);
        long threadId = Thread.currentThread().threadId();
        long before = bean.getThreadAllocatedBytes(threadId);
        workload.run();
        long after = bean.getThreadAllocatedBytes(threadId);
        return Math.max(0, after - before);
    }
}
