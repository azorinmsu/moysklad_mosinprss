package dev.gclab.cache;

import dev.gclab.data.EmulatedProductRepository;
import dev.gclab.domain.Product;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("acceptance")
class WeakReferenceCacheTest {
    @Test
    void shouldReloadProductWhenWeakReferenceIsCleared() {
        EmulatedProductRepository repository = new EmulatedProductRepository(9, 16, 0);
        WeakReferenceProductCache cache = new WeakReferenceProductCache(repository);
        UUID id = repository.factory().idForIndex(5);
        Product first = cache.get(id);
        KeyedWeakReference<Product> reference = cache.entries.get(id);
        reference.clear();
        reference.enqueue();
        Product reloaded = cache.get(id);
        assertThat(reloaded).isEqualTo(first);
        assertThat(reloaded).isNotSameAs(first);
    }

    @Test
    void shouldRetainProductWhileStrongReferenceExists() {
        EmulatedProductRepository repository = new EmulatedProductRepository(9, 16, 0);
        WeakReferenceProductCache cache = new WeakReferenceProductCache(repository);
        UUID id = repository.factory().idForIndex(6);
        Product first = cache.get(id);
        assertThat(cache.entries.get(id).get()).isSameAs(first);
        assertThat(cache.liveValues()).isEqualTo(1);
    }
}
