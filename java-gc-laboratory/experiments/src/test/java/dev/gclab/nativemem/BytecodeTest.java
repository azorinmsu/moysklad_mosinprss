package dev.gclab.nativemem;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BytecodeTest {
    @Test
    void definesAnEmptyClass() {
        GeneratedClassLoader loader = new GeneratedClassLoader(BytecodeTest.class.getClassLoader());
        Class<?> type = loader.define("dev.gclab.generated.SampleEmpty");
        assertThat(type.getName()).isEqualTo("dev.gclab.generated.SampleEmpty");
        assertThat(type.getClassLoader()).isSameAs(loader);
    }
}
