package dev.gclab.allocopt;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class LargeFileProcessingTest {
    @TempDir
    Path tempDir;

    @Test
    @org.junit.jupiter.api.Tag("reproduction")
    void wholeFileProcessorRetainsTheEntireContent() throws Exception {
        Path file = tempDir.resolve("input.bin");
        byte[] payload = new byte[256 * 1024];
        payload[0] = 3;
        payload[payload.length - 1] = 9;
        Files.write(file, payload);
        WholeFileProcessor processor = new WholeFileProcessor();
        long checksum = processor.checksum(file);
        assertThat(checksum).isPositive();
        assertThat(processor.maxBufferBytes()).isGreaterThanOrEqualTo(payload.length);
    }
}
