package dev.gclab.gc;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parser for JDK unified logging ({@code -Xlog:gc*}). Decimal commas produced by
 * non-English locales are accepted. Concurrent phases are not reported as pauses.
 */
public final class GcLogParser {
    private static final Pattern LINE = Pattern.compile(
            "^\\[(?<ts>[^\\]]+)]\\[(?<uptime>\\d+(?:[.,]\\d+)?)s]\\[[^\\]]*\\]\\[[^\\]]*\\]\\s*(?<body>.*)$");
    private static final Pattern DURATION = Pattern.compile("(\\d+(?:[.,]\\d+)?)ms\\s*$");
    private static final Pattern GC_ID = Pattern.compile("GC\\((\\d+)\\)");
    private static final Pattern HEAP = Pattern.compile("(\\d+)([KMG])->(\\d+)([KMG])\\((\\d+)([KMG])\\)");
    private static final Pattern GENERATION = Pattern.compile("(DefNew|Tenured|Eden|From|To):\\s*(\\d+)([KMG])->(\\d+)([KMG])");
    private static final Pattern HUMONGOUS = Pattern.compile("Humongous regions:\\s*(\\d+)->(\\d+)");
    private static final Pattern AGE = Pattern.compile("GC\\((\\d+)\\)\\s+-\\s+age\\s+(\\d+):\\s+(\\d+)\\s+bytes");
    private static final Pattern COLLECTOR = Pattern.compile("Using (Serial|Parallel|G1|Shenandoah|The Z Garbage Collector)");

    public List<GcEvent> parseEvents(String log) {
        List<GcEvent> events = new ArrayList<>();
        if (log == null || log.isBlank()) {
            return events;
        }
        for (String line : log.split("\\R")) {
            parseEvent(line).ifPresent(events::add);
        }
        return events;
    }

    public List<AgeSample> parseAges(String log) {
        List<AgeSample> samples = new ArrayList<>();
        if (log == null) {
            return samples;
        }
        Matcher matcher = AGE.matcher(log);
        while (matcher.find()) {
            samples.add(new AgeSample(
                    Integer.parseInt(matcher.group(1)),
                    Integer.parseInt(matcher.group(2)),
                    Long.parseLong(matcher.group(3))));
        }
        return samples;
    }

    public Optional<String> detectCollector(String log) {
        if (log == null) {
            return Optional.empty();
        }
        Matcher matcher = COLLECTOR.matcher(log);
        if (!matcher.find()) {
            return Optional.empty();
        }
        String name = matcher.group(1);
        if ("The Z Garbage Collector".equals(name)) {
            if (log.contains("Young Generation") || log.contains("ZGenerational")) {
                return Optional.of("ZGC Generational");
            }
            return Optional.of("ZGC");
        }
        return Optional.of(name);
    }

    public int maxHumongousRegions(String log) {
        if (log == null) {
            return 0;
        }
        int max = 0;
        Matcher matcher = HUMONGOUS.matcher(log);
        while (matcher.find()) {
            max = Math.max(max, Integer.parseInt(matcher.group(2)));
        }
        return max;
    }

    private Optional<GcEvent> parseEvent(String line) {
        Matcher lineMatcher = LINE.matcher(line.trim());
        if (!lineMatcher.matches()) {
            return Optional.empty();
        }
        String body = lineMatcher.group("body").trim();
        if (!body.contains("GC(")) {
            return Optional.empty();
        }
        Matcher durationMatcher = DURATION.matcher(body);
        if (!durationMatcher.find()) {
            return Optional.empty();
        }
        boolean pause = body.contains("Pause");
        boolean concurrent = body.contains("Concurrent");
        if (!pause && !concurrent) {
            return Optional.empty();
        }
        Matcher idMatcher = GC_ID.matcher(body);
        if (!idMatcher.find()) {
            return Optional.empty();
        }
        long uptimeNanos = (long) (LogNumbers.parseDouble(lineMatcher.group("uptime")) * 1_000_000_000L);
        long durationNanos = (long) (LogNumbers.parseDouble(durationMatcher.group(1)) * 1_000_000L);
        Long heapBefore = null;
        Long heapAfter = null;
        Long heapCapacity = null;
        Matcher heapMatcher = HEAP.matcher(body);
        if (heapMatcher.find()) {
            heapBefore = LogNumbers.sizeToBytes(Long.parseLong(heapMatcher.group(1)), heapMatcher.group(2));
            heapAfter = LogNumbers.sizeToBytes(Long.parseLong(heapMatcher.group(3)), heapMatcher.group(4));
            heapCapacity = LogNumbers.sizeToBytes(Long.parseLong(heapMatcher.group(5)), heapMatcher.group(6));
        }
        Long youngBefore = null;
        Long youngAfter = null;
        Long oldBefore = null;
        Long oldAfter = null;
        Matcher generation = GENERATION.matcher(body);
        while (generation.find()) {
            long before = LogNumbers.sizeToBytes(Long.parseLong(generation.group(2)), generation.group(3));
            long after = LogNumbers.sizeToBytes(Long.parseLong(generation.group(4)), generation.group(5));
            String name = generation.group(1);
            if ("DefNew".equals(name) || "Eden".equals(name)) {
                youngBefore = before;
                youngAfter = after;
            } else if ("Tenured".equals(name)) {
                oldBefore = before;
                oldAfter = after;
            }
        }
        Integer humongous = null;
        Matcher humongousMatcher = HUMONGOUS.matcher(body);
        if (humongousMatcher.find()) {
            humongous = Integer.parseInt(humongousMatcher.group(2));
        }
        GcEventKind kind = pause ? GcEventKind.PAUSE : GcEventKind.CONCURRENT;
        String name = body.replaceAll("\\s+", " ");
        return Optional.of(new GcEvent(
                Integer.parseInt(idMatcher.group(1)),
                kind,
                name,
                uptimeNanos,
                durationNanos,
                heapBefore,
                heapAfter,
                heapCapacity,
                youngBefore,
                youngAfter,
                oldBefore,
                oldAfter,
                humongous));
    }
}
