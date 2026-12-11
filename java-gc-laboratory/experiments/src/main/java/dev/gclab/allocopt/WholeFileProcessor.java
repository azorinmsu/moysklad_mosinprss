package dev.gclab.allocopt;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class WholeFileProcessor {
    private int maxBufferBytes;

    public long checksum(Path path) throws IOException {
        byte[] all = Files.readAllBytes(path);
        maxBufferBytes = all.length;
        long sum = 0;
        for (byte value : all) {
            sum = (sum + (value & 0xFF)) % 1_000_000_007L;
        }
        return sum;
    }

    public int maxBufferBytes() {
        return maxBufferBytes;
    }
}
