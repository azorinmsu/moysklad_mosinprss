package dev.gclab.cache;

import dev.gclab.data.EmulatedProductRepository;
import dev.gclab.domain.Product;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("acceptance")
class ReferenceQueueConcurrencyTest {
    @Test
    void shouldHandleConcurrentGetAndPut() throws Exception {
        EmulatedProductRepository repository = new EmulatedProductRepository(12, 8, 2_000_000L);
        WeakReferenceProductCache cache = new WeakReferenceProductCache(repository);
        UUID id = repository.factory().idForIndex(4);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger errors = new AtomicInteger();
        Thread reader = new Thread(() -> {
            await(start);
            try {
                assertThat(cache.get(id)).isNotNull();
            } catch (RuntimeException exception) {
                errors.incrementAndGet();
            }
        });
        Thread writer = new Thread(() -> {
            await(start);
            try {
                cache.put(id, repository.factory().create(id));
            } catch (RuntimeException exception) {
                errors.incrementAndGet();
            }
        });
        reader.start();
        writer.start();
        start.countDown();
        reader.join(2_000);
        writer.join(2_000);
        assertThat(errors).hasValue(0);
    }

    @Test
    void shouldAvoidUncontrolledConcurrentReload() throws Exception {
        EmulatedProductRepository repository = new EmulatedProductRepository(12, 8, 20_000_000L);
        SoftReferenceProductCache cache = new SoftReferenceProductCache(repository);
        UUID id = repository.factory().idForIndex(8);
        CountDownLatch start = new CountDownLatch(1);
        Thread[] threads = new Thread[8];
        for (int i = 0; i < threads.length; i++) {
            threads[i] = new Thread(() -> {
                await(start);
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

    private static void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }
}
