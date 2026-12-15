package dev.gclab.category;

import dev.gclab.domain.Category;

/**
 * Builds a deep category chain iteratively. The factory itself must not recurse:
 * a recursive factory would overflow before the experiment starts.
 */
public final class CategoryTreeFactory {
    private CategoryTreeFactory() {
    }

    public static Category chain(int depth) {
        if (depth <= 0) {
            throw new IllegalArgumentException("depth must be positive");
        }
        Category current = new Category("c-" + (depth - 1), java.util.List.of());
        for (int i = depth - 2; i >= 0; i--) {
            current = new Category("c-" + i, java.util.List.of(current));
        }
        return current;
    }

    public static int depth(Category root) {
        int count = 0;
        Category current = root;
        while (current != null) {
            count++;
            current = current.children().isEmpty() ? null : current.children().get(0);
        }
        return count;
    }
}
