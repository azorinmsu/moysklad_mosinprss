package dev.gclab.domain;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Objects;
import java.util.UUID;

/**
 * Product identity is the id. Payload is not part of equality, so two loaded
 * copies of the same sku compare equal while remaining distinct instances.
 */
public final class Product {
    private final UUID id;
    private final String sku;
    private final BigDecimal price;
    private final byte[] payload;

    public Product(UUID id, String sku, BigDecimal price, byte[] payload) {
        this.id = Objects.requireNonNull(id);
        this.sku = Objects.requireNonNull(sku);
        this.price = Objects.requireNonNull(price);
        this.payload = payload == null ? new byte[0] : payload;
    }

    public UUID id() {
        return id;
    }

    public String sku() {
        return sku;
    }

    public BigDecimal price() {
        return price;
    }

    public int payloadBytes() {
        return payload.length;
    }

    public byte[] payloadCopy() {
        return Arrays.copyOf(payload, payload.length);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Product product && id.equals(product.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "Product{id=" + id + ", sku=" + sku + ", price=" + price + ", payloadBytes=" + payload.length + "}";
    }
}
