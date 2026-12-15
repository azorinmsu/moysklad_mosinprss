package dev.gclab.allocopt;

import dev.gclab.data.ProductFactory;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CollectionAllocationTest {
    @Test
    void shouldPreserveCollectionContents() {
        var view = new InefficientOrderProcessor().process(new ProductFactory(2, 0).order(2, 2));
        assertThat(view.indexes()).isEqualTo(List.of(
                0, 1, 2, 3, 4, 5, 6, 7, 8, 9,
                10, 11, 12, 13, 14, 15, 16, 17, 18, 19,
                20, 21, 22, 23, 24, 25, 26, 27, 28, 29,
                30, 31, 32, 33, 34, 35, 36, 37, 38, 39));
    }
}
