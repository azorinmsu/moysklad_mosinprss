package dev.gclab.reference;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("student")
class StudentTask01Test {
    @Test
    @Disabled("Снимите @Disabled и тег student после реализации проверки")
    void shouldExplainStrongAndPhantomReachability() {
        // Arrange
        // Act
        // Assert
        throw new UnsupportedOperationException("TODO: сильно достижимый объект остаётся доступен; PhantomReference.get() возвращает null");
    }
}
