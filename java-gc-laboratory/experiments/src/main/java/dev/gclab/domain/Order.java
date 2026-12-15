package dev.gclab.domain;

import java.math.BigDecimal;
import java.util.Objects;

public record Order(String id, String sku, int quantity, BigDecimal unitPrice) {
    public Order {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(sku, "sku");
        Objects.requireNonNull(unitPrice, "unitPrice");
        if (quantity < 0) {
            throw new IllegalArgumentException("quantity must be non-negative");
        }
    }

    public BigDecimal total() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
