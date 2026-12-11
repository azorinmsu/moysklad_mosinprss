package dev.gclab.category;

import dev.gclab.domain.Category;

public final class RecursiveCategoryTraversal {
    public int count(Category node) {
        int total = 1;
        for (Category child : node.children()) {
            total += count(child);
        }
        return total;
    }
}
