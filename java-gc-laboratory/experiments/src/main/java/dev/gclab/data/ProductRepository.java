package dev.gclab.data;

import dev.gclab.domain.Product;

import java.util.UUID;

public interface ProductRepository {
    Product findById(UUID id);

    long loadCount();

    void resetLoadCount();
}
