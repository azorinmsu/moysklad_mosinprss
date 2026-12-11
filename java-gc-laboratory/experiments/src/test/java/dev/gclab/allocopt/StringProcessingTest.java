package dev.gclab.allocopt;

import dev.gclab.data.ProductFactory;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StringProcessingTest {
    @Test
    void inefficientLabelIsDeterministic() {
        var order = new ProductFactory(1, 0).order(1, 2);
        var first = new InefficientOrderProcessor().process(order);
        var second = new InefficientOrderProcessor().process(order);
        assertThat(first.label()).isEqualTo(second.label());
    }
}
