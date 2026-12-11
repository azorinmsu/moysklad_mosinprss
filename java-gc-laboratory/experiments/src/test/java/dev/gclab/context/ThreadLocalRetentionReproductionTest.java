package dev.gclab.context;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("reproduction")
class ThreadLocalRetentionReproductionTest {
    @AfterEach
    void clean() {
        OrderContextService.resetForTests();
    }

    @Test
    void shouldReproduceContextRetentionAfterRequest() {
        OrderContextService service = new OrderContextService(128);
        service.handle("order-1");
        assertThat(service.current()).isNotNull();
        assertThat(service.current().orderId()).isEqualTo("order-1");
    }

    @Test
    void shouldRetainContextWhileWorkerThreadIsAlive() throws Exception {
        OrderContextService service = new OrderContextService(64);
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            executor.submit(() -> service.handle("pooled")).get();
            OrderContext context = executor.submit(service::current).get();
            assertThat(context).isNotNull();
            assertThat(context.orderId()).isEqualTo("pooled");
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void shouldReproduceContextLeakBetweenRequests() {
        OrderContextService service = new OrderContextService(32);
        assertThat(service.handle("first")).isNull();
        assertThat(service.handle("second")).isEqualTo("first");
    }

    @Test
    void shouldReleaseContextAfterWorkerTermination() throws Exception {
        OrderContextService service = new OrderContextService(32);
        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.submit(() -> service.handle("gone")).get();
        executor.shutdownNow();
        assertThat(executor.awaitTermination(2, TimeUnit.SECONDS)).isTrue();
        assertThat(service.current()).isNull();
    }
}
