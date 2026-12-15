package dev.gclab.reference;

import org.junit.jupiter.api.Test;

import java.lang.ref.WeakReference;

import static org.assertj.core.api.Assertions.assertThat;

class StrongReferenceTest {
    @Test
    void shouldRetainStronglyReachableObject() {
        byte[] strong = new byte[64];
        strong[0] = 7;
        WeakReference<byte[]> weak = new WeakReference<>(strong);
        assertThat(weak.get()).isSameAs(strong);
        assertThat(weak.get()[0]).isEqualTo((byte) 7);
    }
}
