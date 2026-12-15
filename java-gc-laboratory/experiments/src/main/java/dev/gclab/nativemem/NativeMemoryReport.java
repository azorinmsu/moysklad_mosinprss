package dev.gclab.nativemem;

import javax.management.MBeanServer;
import javax.management.ObjectName;
import java.lang.management.ManagementFactory;

public final class NativeMemoryReport {
    private NativeMemoryReport() {
    }

    public static boolean trackingEnabled() {
        return ManagementFactory.getRuntimeMXBean().getInputArguments().stream()
                .anyMatch(arg -> arg.startsWith("-XX:NativeMemoryTracking"));
    }

    public static String invoke(String operation, String... arguments) {
        try {
            MBeanServer server = ManagementFactory.getPlatformMBeanServer();
            ObjectName name = new ObjectName("com.sun.management:type=DiagnosticCommand");
            return (String) server.invoke(
                    name,
                    operation,
                    new Object[]{arguments},
                    new String[]{"[Ljava.lang.String;"});
        } catch (Exception exception) {
            return null;
        }
    }

    public static String nativeMemorySummary() {
        if (!trackingEnabled()) {
            return null;
        }
        return invoke("vmNativeMemory", "summary");
    }

    public static String nativeMemoryBaseline() {
        if (!trackingEnabled()) {
            return null;
        }
        return invoke("vmNativeMemory", "baseline");
    }

    public static String nativeMemoryDiff() {
        if (!trackingEnabled()) {
            return null;
        }
        return invoke("vmNativeMemory", "summary.diff");
    }
}
