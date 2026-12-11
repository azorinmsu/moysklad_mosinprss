package dev.gclab.allocopt;

import dev.gclab.domain.Order;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Correct order mapping that allocates far more than the result needs:
 * string concatenation in a loop, boxing, intermediate collections and BigDecimal churn.
 */
public final class InefficientOrderProcessor {
    public OrderView process(Order order) {
        String label = "";
        for (int i = 0; i < 40; i++) {
            label = label + order.sku() + ":" + i + ";";
        }
        List<Integer> boxed = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            boxed.add(Integer.valueOf(i));
        }
        List<Integer> copy = new ArrayList<>(boxed);
        List<Integer> viaStream = copy.stream().map(Integer::valueOf).collect(Collectors.toList());
        BigDecimal price = new BigDecimal(order.unitPrice().toPlainString());
        for (int i = 0; i < 15; i++) {
            price = price.add(new BigDecimal(Double.toString(i))).add(new BigDecimal(Integer.toString(order.quantity())));
        }
        String rebuilt = new String(label.toCharArray());
        return new OrderView(new String(order.id().toCharArray()), rebuilt, viaStream, price);
    }
}
