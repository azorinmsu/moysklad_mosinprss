package dev.gclab.context;

import java.lang.reflect.Field;

/**
 * Diagnostic view of {@code Thread.threadLocals}. Requires
 * {@code --add-opens java.base/java.lang=ALL-UNNAMED} on JDK 16+.
 * The flag is used only by this inspector; application code does not need it.
 */
public final class ThreadLocalInspector {
    private ThreadLocalInspector() {
    }

    public static int entryCount(Thread thread) {
        try {
            Field threadLocals = Thread.class.getDeclaredField("threadLocals");
            threadLocals.setAccessible(true);
            Object map = threadLocals.get(thread);
            if (map == null) {
                return 0;
            }
            Field table = map.getClass().getDeclaredField("table");
            table.setAccessible(true);
            Object[] entries = (Object[]) table.get(map);
            int count = 0;
            if (entries != null) {
                for (Object entry : entries) {
                    if (entry != null) {
                        count++;
                    }
                }
            }
            return count;
        } catch (RuntimeException | ReflectiveOperationException exception) {
            return -1;
        }
    }
}
