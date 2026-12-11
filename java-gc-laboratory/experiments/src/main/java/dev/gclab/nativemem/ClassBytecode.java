package dev.gclab.nativemem;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Builds a public class with a no-arg constructor and no fields. */
public final class ClassBytecode {
    private ClassBytecode() {
    }

    public static byte[] emptyClass(String binaryName) {
        String internal = binaryName.replace('.', '/');
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeInt(0xCAFEBABE);
            out.writeShort(0);
            out.writeShort(61);
            String[] utf8 = {
                    internal,
                    "java/lang/Object",
                    "<init>",
                    "()V",
                    "Code"
            };
            out.writeShort(1 + utf8.length + 4);
            int utf1 = 1;
            for (String value : utf8) {
                out.writeByte(1);
                byte[] data = value.getBytes(StandardCharsets.UTF_8);
                out.writeShort(data.length);
                out.write(data);
            }
            int classThis = utf1 + utf8.length;
            out.writeByte(7);
            out.writeShort(utf1);
            int classSuper = classThis + 1;
            out.writeByte(7);
            out.writeShort(utf1 + 1);
            int nameAndType = classSuper + 1;
            out.writeByte(12);
            out.writeShort(utf1 + 2);
            out.writeShort(utf1 + 3);
            int methodRef = nameAndType + 1;
            out.writeByte(10);
            out.writeShort(classSuper);
            out.writeShort(nameAndType);

            out.writeShort(0x0021);
            out.writeShort(classThis);
            out.writeShort(classSuper);
            out.writeShort(0);
            out.writeShort(0);
            out.writeShort(1);
            out.writeShort(0x0001);
            out.writeShort(utf1 + 2);
            out.writeShort(utf1 + 3);
            out.writeShort(1);
            out.writeShort(utf1 + 4);
            byte[] code = {0x2A, (byte) 0xB7, 0x00, (byte) methodRef, (byte) 0xB1};
            out.writeInt(2 + 2 + 4 + code.length + 2 + 2);
            out.writeShort(1);
            out.writeShort(1);
            out.writeInt(code.length);
            out.write(code);
            out.writeShort(0);
            out.writeShort(0);
            out.writeShort(0);
            out.flush();
            return bytes.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
