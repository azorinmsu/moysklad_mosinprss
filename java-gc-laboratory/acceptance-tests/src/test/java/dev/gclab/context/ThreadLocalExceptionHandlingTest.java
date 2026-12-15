package dev.gclab.context;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("acceptance")
class ThreadLocalExceptionHandlingTest {
    @Test
    void shouldReduceRetainedMemoryAfterCleanup() {
        OrderContextService service = new OrderContextService(8 * 1024);
        service.handle("kept");
        assertThat(service.current()).isNull();
    }

    @Test
    void exceptionStillReportsTheFailure() {
        OrderContextService service = new OrderContextService(8);
        assertThatThrownBy(() -> service.handle("fail-x")).hasMessageContaining("fail-x");
    }
}
