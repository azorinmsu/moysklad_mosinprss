package dev.gclab.gc;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

public record CollectorCatalog(String id, String displayName, List<String> jvmArguments, List<String> beanNameMarkers) {
    public static final List<CollectorCatalog> SUPPORTED = List.of(
            new CollectorCatalog("serial", "Serial", List.of("-XX:+UseSerialGC"), List.of("Copy", "MarkSweepCompact")),
            new CollectorCatalog("parallel", "Parallel", List.of("-XX:+UseParallelGC"), List.of("PS Scavenge", "PS MarkSweep")),
            new CollectorCatalog("g1", "G1", List.of("-XX:+UseG1GC"), List.of("G1 Young Generation")),
            new CollectorCatalog("zgc", "ZGC", List.of("-XX:+UseZGC", "-XX:-ZGenerational"), List.of("ZGC Pauses")),
            new CollectorCatalog("zgc-generational", "Generational ZGC",
                    List.of("-XX:+UseZGC", "-XX:+ZGenerational"), List.of("ZGC Minor Pauses")),
            new CollectorCatalog("shenandoah", "Shenandoah", List.of("-XX:+UseShenandoahGC"), List.of("Shenandoah Pauses"))
    );

    public static Optional<CollectorCatalog> byId(String id) {
        String normalized = id.toLowerCase(Locale.ROOT);
        return SUPPORTED.stream().filter(collector -> collector.id().equals(normalized)).findFirst();
    }
}
