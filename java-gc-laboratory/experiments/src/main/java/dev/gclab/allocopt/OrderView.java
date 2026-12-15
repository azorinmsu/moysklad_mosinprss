package dev.gclab.allocopt;

import java.math.BigDecimal;
import java.util.List;

public record OrderView(String orderId, String label, List<Integer> indexes, BigDecimal price) {
}
