package dev.gclab.domain;

/**
 * Explicit leak specimen used by the reproduction test.
 * The reference solution must not "fix" this class: the reproduction scenario has to keep failing closed.
 */
public final class LeakyProductMetadata {
    private final Product product;
    private final String label;

    public LeakyProductMetadata(Product product) {
        this.product = product;
        this.label = product.sku();
    }

    public String label() {
        return label;
    }

    public boolean retainsKey(Product key) {
        return product == key;
    }
}
