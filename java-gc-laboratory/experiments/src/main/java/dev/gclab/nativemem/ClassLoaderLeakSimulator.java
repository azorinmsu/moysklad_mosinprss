package dev.gclab.nativemem;

import java.util.ArrayList;
import java.util.List;

/** Keeps every generated ClassLoader strongly reachable. */
public final class ClassLoaderLeakSimulator {
    private final List<ClassLoader> loaders = new ArrayList<>();

    public int load(int count) {
        for (int i = 0; i < count; i++) {
            GeneratedClassLoader loader = new GeneratedClassLoader(ClassLoaderLeakSimulator.class.getClassLoader());
            Class<?> type = loader.define("dev.gclab.generated.Dyn" + System.nanoTime() + "_" + i);
            if (type.getClassLoader() != loader) {
                throw new IllegalStateException("class was not defined by the generated loader");
            }
            loaders.add(loader);
        }
        return loaders.size();
    }

    public int retainedLoaders() {
        return loaders.size();
    }

    /**
     * Loads classes and drops the loader immediately. Used by the unloading experiment,
     * not by the leak reproduction.
     */
    public int loadWithoutRetaining(int count) {
        for (int i = 0; i < count; i++) {
            GeneratedClassLoader loader = new GeneratedClassLoader(ClassLoaderLeakSimulator.class.getClassLoader());
            Class<?> type = loader.define("dev.gclab.generated.Drop" + System.nanoTime() + "_" + i);
            if (type.getClassLoader() != loader) {
                throw new IllegalStateException("class was not defined by the generated loader");
            }
        }
        return count;
    }

    public void releaseAll() {
        throw new UnsupportedOperationException(
                "TODO: уберите сильные ссылки на ClassLoader, чтобы классы могли быть выгружены");
    }
}
