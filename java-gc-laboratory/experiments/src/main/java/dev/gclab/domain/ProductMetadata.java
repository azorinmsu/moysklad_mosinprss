package dev.gclab.domain;

public class ProductMetadata {
    private final String label;

    public ProductMetadata(Product product) {
        this.label = product.sku();
    }

    public String label() {
        return label;
    }

    public boolean retainsKey(Product key) {
        return false;
    }
}
