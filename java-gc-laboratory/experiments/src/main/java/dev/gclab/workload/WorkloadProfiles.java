package dev.gclab.workload;

public record WorkloadProfiles(String name, int warmupSeconds, int measureSeconds, int targetRps, int uniqueProducts, int payloadBytes) {
    public static WorkloadProfiles smoke() {
        return new WorkloadProfiles("smoke", 10, 30, 5, 100, 1024);
    }

    public static WorkloadProfiles development() {
        return new WorkloadProfiles("development", 30, 90, 20, 2_000, 4096);
    }

    public static WorkloadProfiles full() {
        return new WorkloadProfiles("full", 120, 300, 100, 20_000, 8192);
    }

    public static WorkloadProfiles soak() {
        return new WorkloadProfiles("soak", 120, 1_800, 50, 50_000, 8192);
    }

    public static WorkloadProfiles byName(String name) {
        return switch (name) {
            case "development" -> development();
            case "full" -> full();
            case "soak" -> soak();
            default -> smoke();
        };
    }
}
