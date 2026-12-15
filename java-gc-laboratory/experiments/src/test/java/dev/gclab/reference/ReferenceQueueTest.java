package dev.gclab.reference;

import org.junit.jupiter.api.Test;

import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;

import static org.assertj.core.api.Assertions.assertThat;

class ReferenceQueueTest {
    @Test
    void shouldObserveClearedReferenceInReferenceQueue() {
        ReferenceQueue<Object> queue = new ReferenceQueue<>();
        Object value = new Object();
        WeakReference<Object> weak = new WeakReference<>(value, queue);
        weak.clear();
        assertThat(weak.enqueue()).isTrue();
        assertThat(queue.poll()).isSameAs(weak);
        assertThat(weak.enqueue()).isFalse();
    }
}
