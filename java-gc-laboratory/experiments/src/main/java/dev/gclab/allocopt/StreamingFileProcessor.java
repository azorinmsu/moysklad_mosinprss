package dev.gclab.allocopt;

import java.io.IOException;
import java.nio.file.Path;

public final class StreamingFileProcessor {
    public long checksum(Path path) throws IOException {
        throw new UnsupportedOperationException(
                "TODO: посчитайте ту же контрольную сумму, не загружая файл целиком");
    }

    public int maxBufferBytes() {
        throw new UnsupportedOperationException("TODO: верните максимальный размер использованного буфера");
    }
}
