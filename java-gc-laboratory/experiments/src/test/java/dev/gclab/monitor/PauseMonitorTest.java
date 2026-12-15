package dev.gclab.monitor;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class PauseMonitorTest {
    @Test
    void shouldDetectUnexpectedExecutionDelay() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        PauseMonitor monitor = new PauseMonitor(1_000_000L, 500_000L, nanos -> {
            if (calls.getAndIncrement() == 0) {
                Thread.sleep(30);
            }
        });
        monitor.recordInterval(10_000_000L, 50_000_000L, 123L);
        assertThat(monitor.samples()).hasSize(1);
        assertThat(monitor.samples().get(0).delayNanos()).isEqualTo(40_000_000L);

        monitor.start();
        Thread.sleep(80);
        monitor.close();
        assertThat(monitor.samples().size()).isGreaterThanOrEqualTo(1);
    }
}
