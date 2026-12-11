package dev.gclab.context;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("acceptance")
class ThreadLocalCleanupAcceptanceTest {
    @AfterEach
    void clean() {
        OrderContextService.resetForTests();
    }

    @Test
    void shouldRemoveContextAfterSuccessfulRequest() {
        OrderContextService service = new OrderContextService(32);
        service.handle("order-a");
        assertThat(service.current()).isNull();
    }

    @Test
    void shouldRemoveContextAfterException() {
        OrderContextService service = new OrderContextService(32);
        assertThatThrownBy(() -> service.handle("fail-order")).isInstanceOf(IllegalStateException.class);
        assertThat(service.current()).isNull();
    }

    @Test
    void shouldNotExposePreviousRequestContext() throws Exception {
        OrderContextService service = new OrderContextService(32);
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            executor.submit(() -> service.handle("one")).get();
            String leaked = executor.submit(() -> service.handle("two")).get();
            assertThat(leaked).isNull();
            OrderContext current = executor.submit(service::current).get();
            assertThat(current).isNull();
        } finally {
            executor.shutdownNow();
        }
    }
}
