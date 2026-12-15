package dev.gclab.allocopt;

import dev.gclab.data.ProductFactory;
import dev.gclab.domain.Order;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class OrderProcessingCorrectnessTest {
    @Test
    void shouldPreserveOrderProcessingResult() {
        Order order = new ProductFactory(11, 0).order(3, 4);
        OrderView view = new InefficientOrderProcessor().process(order);
        assertThat(view.orderId()).isEqualTo(order.id());
        assertThat(view.indexes()).containsExactlyElementsOf(java.util.stream.IntStream.range(0, 40).boxed().toList());
        assertThat(view.label()).startsWith(order.sku());
        BigDecimal expected = order.unitPrice()
                .add(BigDecimal.valueOf(105))
                .add(BigDecimal.valueOf(15L * order.quantity()));
        assertThat(view.price()).isEqualByComparingTo(expected);
    }
}
