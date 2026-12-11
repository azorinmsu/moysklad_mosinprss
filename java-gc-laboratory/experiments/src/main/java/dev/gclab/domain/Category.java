package dev.gclab.domain;

import java.util.List;

public record Category(String name, List<Category> children) {
    public Category {
        children = children == null ? List.of() : List.copyOf(children);
    }
}
