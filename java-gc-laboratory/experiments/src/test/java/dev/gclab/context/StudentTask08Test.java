package dev.gclab.context;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("student")
class StudentTask08Test {
    @Test
    @Disabled("Снимите @Disabled и тег student после реализации проверки")
    void shouldRemoveContextAfterSuccessfulRequest() {
        // Arrange
        // Act
        // Assert
        throw new UnsupportedOperationException("TODO: после handle() контекст текущего потока должен быть пуст, в том числе при исключении");
    }
}
