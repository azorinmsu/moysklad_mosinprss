package dev.gclab.cache;

import dev.gclab.domain.Product;
import dev.gclab.domain.ProductMetadata;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Weak keys, strong values. Not thread-safe. A value that points back at the key
 * keeps the entry alive. See {@link ProductMetadata}.
 */
public final class WeakHashMapProductCache {
    private final Map<Product, ProductMetadata> entries = new WeakHashMap<>();

    public void put(Product product) {
        entries.put(product, new ProductMetadata(product));
    }

    public ProductMetadata get(Product product) {
        return entries.get(product);
    }

    public int size() {
        return entries.size();
    }

    public Map<Product, ProductMetadata> entries() {
        return entries;
    }
}
