package dev.gclab.allocopt;

import dev.gclab.domain.Order;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.IntStream;

public final class OptimizedOrderProcessor {
    private static final int LOOP_COUNT = 40;
    private static final List<Integer> INDEXES = IntStream.range(0, LOOP_COUNT).boxed().toList();

    public OrderView process(Order order) {
        String sku = order.sku();
        StringBuilder label = new StringBuilder(LOOP_COUNT * (sku.length() + 4));
        for (int i = 0; i < LOOP_COUNT; i++) {
            label.append(sku).append(':').append(i).append(';');
        }
        BigDecimal price = order.unitPrice().add(BigDecimal.valueOf(105L + 15L * order.quantity()));
        return new OrderView(order.id(), label.toString(), INDEXES, price);
    }
}
