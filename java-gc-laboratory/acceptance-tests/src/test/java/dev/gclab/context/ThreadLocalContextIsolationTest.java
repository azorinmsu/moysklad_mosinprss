package dev.gclab.context;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("acceptance")
class ThreadLocalContextIsolationTest {
    @Test
    void contextsDoNotLeakAcrossThreads() throws Exception {
        OrderContextService service = new OrderContextService(16);
        Thread worker = new Thread(() -> service.handle("thread-a"));
        worker.start();
        worker.join();
        assertThat(service.current()).isNull();
    }
}
