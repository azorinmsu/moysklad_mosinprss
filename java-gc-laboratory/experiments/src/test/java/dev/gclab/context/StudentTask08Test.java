package dev.gclab.context;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StudentTask08Test {
    @AfterEach
    void cleanup() {
        OrderContextService.resetForTests();
    }

    @Test
    void shouldRemoveContextAfterSuccessfulRequest() {
        OrderContextService service = new OrderContextService(128);
        assertThat(service.handle("order-1")).isNull();
        assertThat(service.current()).isNull();

        assertThatThrownBy(() -> service.handle("fail-2"))
                .isInstanceOf(IllegalStateException.class);
        assertThat(service.current()).isNull();
    }
}
