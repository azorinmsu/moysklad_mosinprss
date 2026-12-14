package dev.gclab.category;

import dev.gclab.domain.Category;

import java.util.ArrayDeque;
import java.util.Deque;

public final class IterativeCategoryTraversal {
    public int count(Category root) {
        if (root == null) {
            return 0;
        }
        int total = 0;
        Deque<Category> stack = new ArrayDeque<>();
        stack.push(root);
        while (!stack.isEmpty()) {
            Category node = stack.pop();
            total++;
            for (Category child : node.children()) {
                stack.push(child);
            }
        }
        return total;
    }
}
