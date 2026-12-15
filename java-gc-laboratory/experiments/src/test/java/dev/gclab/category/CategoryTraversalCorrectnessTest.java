package dev.gclab.category;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CategoryTraversalCorrectnessTest {
    @Test
    void shouldGenerateDeepCategoryTreeWithoutRecursion() {
        var root = CategoryTreeFactory.chain(5_000);
        assertThat(CategoryTreeFactory.depth(root)).isEqualTo(5_000);
        assertThat(new RecursiveCategoryTraversal().count(CategoryTreeFactory.chain(100))).isEqualTo(100);
    }
}
