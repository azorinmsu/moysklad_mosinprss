package dev.gclab.cache;

import dev.gclab.data.EmulatedProductRepository;
import dev.gclab.domain.Product;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class StudentTask07Test {
    @Test
    void shouldReloadProductWhenSoftReferenceIsCleared() {
        EmulatedProductRepository repository = new EmulatedProductRepository(7, 32, 0);
        SoftReferenceProductCache cache = new SoftReferenceProductCache(repository);
        UUID id = repository.factory().idForIndex(1);

        Product initial = cache.get(id);
        KeyedSoftReference<Product> oldRef = cache.entries.get(id);
        oldRef.clear();
        assertThat(oldRef.enqueue()).isTrue();

        Product replacement = repository.factory().create(id);
        cache.put(id, replacement);
        cache.drainReferenceQueue();

        assertThat(cache.entries.get(id).get()).isSameAs(replacement);
        assertThat(cache.clearedReferences()).isEqualTo(1);
        assertThat(cache.get(id)).isSameAs(replacement);

        KeyedSoftReference<Product> currentRef = cache.entries.get(id);
        currentRef.clear();
        currentRef.enqueue();
        Product reloaded = cache.get(id);
        assertThat(reloaded).isEqualTo(initial);
        assertThat(reloaded).isNotSameAs(replacement);
        assertThat(repository.loadCount()).isEqualTo(2);
    }
}
