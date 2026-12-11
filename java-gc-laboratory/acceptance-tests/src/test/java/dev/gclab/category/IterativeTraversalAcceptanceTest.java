package dev.gclab.category;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("acceptance")
class IterativeTraversalAcceptanceTest {
    @Test
    void shouldTraverseDeepTreeWithoutStackOverflow() {
        var root = CategoryTreeFactory.chain(100_000);
        assertThat(new IterativeCategoryTraversal().count(root)).isEqualTo(100_000);
    }

    @Test
    void shouldReturnIdenticalTraversalResult() {
        var root = CategoryTreeFactory.chain(300);
        assertThat(new IterativeCategoryTraversal().count(root))
                .isEqualTo(new RecursiveCategoryTraversal().count(root));
    }
}
