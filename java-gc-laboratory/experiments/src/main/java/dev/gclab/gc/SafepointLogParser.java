package dev.gclab.gc;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SafepointLogParser {
    private static final Pattern LINE = Pattern.compile(
            "^\\[(?<ts>[^\\]]+)]\\[(?<uptime>\\d+(?:[.,]\\d+)?)s]\\[[^\\]]*\\]\\[[^\\]]*\\]\\s*(?<body>.*)$");
    private static final Pattern SAFEPOINT = Pattern.compile(
            "Safepoint \"(?<name>[^\"]+)\", Time since last: (?<since>\\d+) ns, "
                    + "Reaching safepoint: (?<reaching>\\d+) ns, Cleanup: (?<cleanup>\\d+) ns, "
                    + "At safepoint: (?<at>\\d+) ns, Leaving safepoint: (?<leaving>\\d+) ns, "
                    + "Total: (?<total>\\d+) ns");

    public List<SafepointEvent> parse(String log) {
        List<SafepointEvent> events = new ArrayList<>();
        if (log == null || log.isBlank()) {
            return events;
        }
        for (String line : log.split("\\R")) {
            Matcher lineMatcher = LINE.matcher(line.trim());
            if (!lineMatcher.matches()) {
                continue;
            }
            Matcher matcher = SAFEPOINT.matcher(lineMatcher.group("body"));
            if (!matcher.find()) {
                continue;
            }
            long uptimeNanos = (long) (LogNumbers.parseDouble(lineMatcher.group("uptime")) * 1_000_000_000L);
            events.add(new SafepointEvent(
                    matcher.group("name"),
                    uptimeNanos,
                    Long.parseLong(matcher.group("since")),
                    Long.parseLong(matcher.group("reaching")),
                    Long.parseLong(matcher.group("cleanup")),
                    Long.parseLong(matcher.group("at")),
                    Long.parseLong(matcher.group("leaving")),
                    Long.parseLong(matcher.group("total"))));
        }
        return events;
    }
}
