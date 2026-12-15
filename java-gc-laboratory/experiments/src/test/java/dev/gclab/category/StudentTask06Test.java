package dev.gclab.category;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StudentTask06Test {
    @Test
    void shouldTraverseDeepTreeWithoutStackOverflow() {
        var deep = CategoryTreeFactory.chain(1000);
        var shallow = CategoryTreeFactory.chain(200);

        assertThat(new IterativeCategoryTraversal().count(deep)).isEqualTo(1000);
        assertThat(new IterativeCategoryTraversal().count(shallow))
                .isEqualTo(new RecursiveCategoryTraversal().count(shallow));
    }
}
