package dev.gclab.report;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("student")
class StudentTask04Test {
    @Test
    @Disabled("Снимите @Disabled и тег student после реализации проверки")
    void shouldGenerateIdenticalReportAfterOptimization() {
        // Arrange
        // Act
        // Assert
        throw new UnsupportedOperationException("TODO: сравните NaiveReportService и OptimizedReportGenerator на одном seed");
    }
}
