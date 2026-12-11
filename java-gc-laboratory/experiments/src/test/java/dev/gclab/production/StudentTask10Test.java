package dev.gclab.production;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("student")
class StudentTask10Test {
    @Test
    @Disabled("Снимите @Disabled и тег student после реализации проверки")
    void shouldMaintainStableRetainedMemory() {
        // Arrange
        // Act
        // Assert
        throw new UnsupportedOperationException("TODO: после серии заказов кеш, отчёты и число потоков должны быть ограничены");
    }
}
