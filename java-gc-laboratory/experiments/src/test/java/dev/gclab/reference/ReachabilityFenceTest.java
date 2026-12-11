package dev.gclab.reference;

import org.junit.jupiter.api.Test;

import java.lang.ref.Reference;
import java.lang.ref.WeakReference;

import static org.assertj.core.api.Assertions.assertThat;

class ReachabilityFenceTest {
    @Test
    void shouldKeepObjectReachableUntilFence() {
        byte[] value = new byte[]{1, 2, 3};
        WeakReference<byte[]> weak = new WeakReference<>(value);
        assertThat(weak.get()).isSameAs(value);
        Reference.reachabilityFence(value);
        assertThat(weak.get()).containsExactly(1, 2, 3);
    }
}
