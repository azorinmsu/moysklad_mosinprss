package dev.gclab.allocopt;

import dev.gclab.data.ProductFactory;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BoxingExperimentTest {
    @Test
    void shouldPreserveNumericPrecision() {
        var order = new ProductFactory(8, 0).order(6, 3);
        var view = new InefficientOrderProcessor().process(order);
        assertThat(view.price().scale()).isGreaterThanOrEqualTo(2);
        assertThat(view.indexes()).hasSize(40);
        assertThat(view.indexes().get(10)).isEqualTo(10);
    }
}
