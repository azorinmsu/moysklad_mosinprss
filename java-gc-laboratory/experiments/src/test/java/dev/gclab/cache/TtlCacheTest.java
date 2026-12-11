package dev.gclab.cache;

import dev.gclab.data.EmulatedProductRepository;
import dev.gclab.time.ManualClock;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class TtlCacheTest {
    @Test
    void shouldExpireEntriesAfterConfiguredTtl() {
        EmulatedProductRepository repository = new EmulatedProductRepository(3, 16, 0);
        ManualClock clock = new ManualClock(1_000);
        TtlProductCache cache = new TtlProductCache(repository, clock, Duration.ofSeconds(5));
        var id = repository.factory().idForIndex(1);
        var first = cache.get(id);
        clock.advance(Duration.ofSeconds(4));
        assertThat(cache.get(id)).isSameAs(first);
        clock.advance(Duration.ofSeconds(2));
        var reloaded = cache.get(id);
        assertThat(reloaded).isNotSameAs(first);
        assertThat(repository.loadCount()).isEqualTo(2);
    }
}
