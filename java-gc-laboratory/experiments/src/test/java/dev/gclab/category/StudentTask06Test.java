package dev.gclab.category;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("student")
class StudentTask06Test {
    @Test
    @Disabled("Снимите @Disabled и тег student после реализации проверки")
    void shouldTraverseDeepTreeWithoutStackOverflow() {
        // Arrange
        // Act
        // Assert
        throw new UnsupportedOperationException("TODO: обойдите цепочку глубиной 1000 итеративно");
    }
}
