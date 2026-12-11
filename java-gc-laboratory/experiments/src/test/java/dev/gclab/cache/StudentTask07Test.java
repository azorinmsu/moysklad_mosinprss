package dev.gclab.cache;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("student")
class StudentTask07Test {
    @Test
    @Disabled("Снимите @Disabled и тег student после реализации проверки")
    void shouldReloadProductWhenSoftReferenceIsCleared() {
        // Arrange
        // Act
        // Assert
        throw new UnsupportedOperationException("TODO: очистите SoftReference, поставьте её в очередь и убедитесь, что get загружает товар заново, не удаляя новую запись");
    }
}
