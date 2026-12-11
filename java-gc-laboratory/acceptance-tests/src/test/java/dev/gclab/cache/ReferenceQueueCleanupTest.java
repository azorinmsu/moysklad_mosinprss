package dev.gclab.cache;

import dev.gclab.data.EmulatedProductRepository;
import dev.gclab.domain.Product;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("acceptance")
class ReferenceQueueCleanupTest {
    @Test
    void shouldRemoveClearedReferencesUsingReferenceQueue() {
        EmulatedProductRepository repository = new EmulatedProductRepository(10, 8, 0);
        WeakReferenceProductCache cache = new WeakReferenceProductCache(repository);
        UUID id = repository.factory().idForIndex(1);
        cache.get(id);
        KeyedWeakReference<Product> reference = cache.entries.get(id);
        reference.clear();
        reference.enqueue();
        cache.drainReferenceQueue();
        assertThat(cache.size()).isZero();
        assertThat(cache.clearedReferences()).isEqualTo(1);
    }

    @Test
    void shouldReproduceAccumulationOfClearedWeakReferences() {
        EmulatedProductRepository repository = new EmulatedProductRepository(10, 8, 0);
        WeakReferenceProductCache cache = new WeakReferenceProductCache(repository);
        UUID id = repository.factory().idForIndex(2);
        cache.put(id, repository.factory().create(id));
        cache.entries.get(id).clear();
        assertThat(cache.liveValues()).isZero();
        assertThat(cache.size()).isEqualTo(1);
    }
}
