package dev.gclab.allocopt;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public final class StreamingFileProcessor {
    private static final int BUFFER_SIZE = 8192;
    private int maxBufferBytes;

    public long checksum(Path path) throws IOException {
        byte[] buffer = new byte[BUFFER_SIZE];
        long sum = 0;
        int maxRead = 0;
        try (InputStream input = Files.newInputStream(path)) {
            int read;
            while ((read = input.read(buffer)) != -1) {
                if (read > maxRead) {
                    maxRead = read;
                }
                for (int i = 0; i < read; i++) {
                    sum = (sum + (buffer[i] & 0xFF)) % 1_000_000_007L;
                }
            }
        }
        this.maxBufferBytes = maxRead;
        return sum;
    }

    public int maxBufferBytes() {
        return maxBufferBytes;
    }
}
