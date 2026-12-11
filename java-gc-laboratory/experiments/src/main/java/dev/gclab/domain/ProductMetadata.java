package dev.gclab.domain;

/**
 * Metadata stored as a WeakHashMap value.
 * The baseline implementation keeps a strong reference to the product key,
 * which prevents the key from becoming weakly reachable.
 */
public class ProductMetadata {
    private final Product product;
    private final String label;

    public ProductMetadata(Product product) {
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
