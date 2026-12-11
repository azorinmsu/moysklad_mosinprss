package dev.gclab.app.api;

import java.math.BigDecimal;

public record OrderResponse(String orderId, String sku, int quantity, BigDecimal total) {
}
