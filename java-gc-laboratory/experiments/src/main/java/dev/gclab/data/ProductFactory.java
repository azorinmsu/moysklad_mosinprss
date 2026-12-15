package dev.gclab.data;

import dev.gclab.domain.Order;
import dev.gclab.domain.Product;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Random;
import java.util.UUID;

/**
 * Deterministic data factory. It does not retain created products.
 */
public final class ProductFactory {
    private final long seed;
    private final int payloadBytes;

    public ProductFactory(long seed, int payloadBytes) {
        if (payloadBytes < 0) {
            throw new IllegalArgumentException("payloadBytes must be non-negative");
        }
        this.seed = seed;
        this.payloadBytes = payloadBytes;
    }

    public UUID idForIndex(long index) {
        return new UUID(seed, index);
    }

    public Product create(long index) {
        return create(idForIndex(index));
    }

    public Product create(UUID id) {
        Random random = new Random(seed ^ id.getLeastSignificantBits() ^ id.getMostSignificantBits());
        String sku = "SKU-" + Long.toUnsignedString(id.getLeastSignificantBits(), 36);
        BigDecimal price = BigDecimal.valueOf(100 + Math.floorMod(random.nextInt(), 50_000), 2);
        byte[] payload = new byte[payloadBytes];
        random.nextBytes(payload);
        if (payloadBytes > 0) {
            payload[0] = (byte) (id.getLeastSignificantBits() & 0x7F);
        }
        return new Product(id, sku, price, payload);
    }

    public Order order(long index, int quantity) {
        Product product = create(index);
        return new Order("ORD-" + index, product.sku(), quantity, product.price());
    }

    public static BigDecimal money(long units) {
        return BigDecimal.valueOf(units).movePointLeft(2).setScale(2, RoundingMode.UNNECESSARY);
    }
}
