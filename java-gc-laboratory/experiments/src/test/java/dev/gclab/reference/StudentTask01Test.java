package dev.gclab.reference;

import org.junit.jupiter.api.Test;

import java.lang.ref.*;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

class StudentTask01Test {
    @Test
    void shouldExplainStrongAndPhantomReachability() {
        ReferenceQueue<byte[]> queue = new ReferenceQueue<>();

        byte[] payload = new byte[128]; // мы создали сильную ссылку тута
        payload[0] = 42; // для проверки самого объекта

        WeakReference<byte[]> weak = new WeakReference<>(payload);
        SoftReference<byte[]> soft = new SoftReference<>(payload);
        PhantomReference<byte[]> phantom = new PhantomReference<>(payload, queue);

        // при наличии СИЛЬНОЙ ссылки мягкая и слабая равны сильной
        assertThat(weak.get()).isSameAs(payload);
        assertThat(soft.get()).isSameAs(payload);

        assertThat(phantom.get()).isNull();
        assertThat(queue.poll()).isNull();

        // удержание локальной переменной
        Reference.reachabilityFence(payload);
        assertThat(weak.get()).isSameAs(payload);

        assertThat(
                Objects.requireNonNull(weak.get())[0]
        ).isEqualTo((byte) 42);
    }
}
