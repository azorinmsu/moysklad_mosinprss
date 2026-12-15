package dev.gclab.cache;

import dev.gclab.domain.Product;

import java.util.UUID;

public interface ProductCache {
    Product get(UUID id);

    void put(UUID id, Product product);

    int size();

    long liveValues();

    CacheStats stats();

    void clear();
}
