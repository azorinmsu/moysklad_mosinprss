package dev.gclab.cache;

import dev.gclab.data.ProductFactory;
import dev.gclab.domain.Product;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

import static org.assertj.core.api.Assertions.assertThat;

class WeakHashMapExperimentTest {
    @Test
    void equalProductsShareAKeyAndTheMapIsNotAConcurrentMap() {
        ProductFactory factory = new ProductFactory(9, 8);
        Product first = factory.create(1);
        Product second = factory.create(1);
        assertThat(first).isEqualTo(second);
        assertThat(first).isNotSameAs(second);
        WeakHashMapProductCache cache = new WeakHashMapProductCache();
        cache.put(first);
        assertThat(cache.get(second).label()).isEqualTo(first.sku());
        assertThat(cache.entries()).isInstanceOf(WeakHashMap.class);
        assertThat(cache.entries()).isNotInstanceOf(java.util.concurrent.ConcurrentMap.class);
        Map<Product, String> guarded = Collections.synchronizedMap(new WeakHashMap<>());
        guarded.put(first, "meta");
        assertThat(guarded.get(second)).isEqualTo("meta");
    }

    @Test
    @Tag("jvm-experiment")
    @Timeout(15)
    void shouldObserveWeakHashMapEntryRemoval() throws Exception {
        Product key = new ProductFactory(9, 8).create(4);
        WeakHashMap<Product, String> map = new WeakHashMap<>();
        map.put(key, "meta");
        assertThat(map.get(key)).isEqualTo("meta");
        ReferenceQueue<Product> queue = new ReferenceQueue<>();
        WeakReference<Product> probe = new WeakReference<>(key, queue);
        key = null;
        long deadline = System.nanoTime() + 5_000_000_000L;
        while (queue.poll() == null && System.nanoTime() < deadline) {
            System.gc();
            Thread.sleep(20);
        }
        Assumptions.assumeTrue(probe.get() == null, "INCONCLUSIVE: the key stayed reachable");
        map.size();
        assertThat(map.isEmpty()).isTrue();
    }
}
