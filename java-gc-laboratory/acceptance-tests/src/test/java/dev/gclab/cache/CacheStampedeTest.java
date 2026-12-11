package dev.gclab.cache;

import dev.gclab.data.EmulatedProductRepository;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("acceptance")
class CacheStampedeTest {
    @Test
    void singleFlightKeepsRepositoryLoadAtOne() throws Exception {
        EmulatedProductRepository repository = new EmulatedProductRepository(13, 8, 15_000_000L);
        WeakReferenceProductCache cache = new WeakReferenceProductCache(repository);
        UUID id = repository.factory().idForIndex(1);
        CountDownLatch start = new CountDownLatch(1);
        Thread[] threads = new Thread[6];
        for (int i = 0; i < threads.length; i++) {
            threads[i] = new Thread(() -> {
                try {
                    start.await();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                }
                cache.get(id);
            });
            threads[i].start();
        }
        start.countDown();
        for (Thread thread : threads) {
            thread.join(3_000);
        }
        assertThat(repository.loadCount()).isEqualTo(1);
    }
}
