package dev.gclab.gc;

final class LogNumbers {
    private LogNumbers() {
    }

    static double parseDouble(String raw) {
        return Double.parseDouble(raw.trim().replace(',', '.'));
    }

    static long parseLong(String raw) {
        return Long.parseLong(raw.trim());
    }

    static long sizeToBytes(long value, String unit) {
        return switch (unit) {
            case "B", "" -> value;
            case "K" -> value * 1024L;
            case "M" -> value * 1024L * 1024L;
            case "G" -> value * 1024L * 1024L * 1024L;
            default -> throw new IllegalArgumentException("Unknown size unit " + unit);
        };
    }
}
