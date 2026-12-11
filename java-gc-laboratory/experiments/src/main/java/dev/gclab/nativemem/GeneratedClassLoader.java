package dev.gclab.nativemem;

public final class GeneratedClassLoader extends ClassLoader {
    public GeneratedClassLoader(ClassLoader parent) {
        super(parent);
    }

    public Class<?> define(String binaryName) {
        byte[] bytes = ClassBytecode.emptyClass(binaryName);
        return defineClass(binaryName, bytes, 0, bytes.length);
    }
}
