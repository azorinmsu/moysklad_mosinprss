package dev.gclab.monitor;

public enum DelayCause {
    GC_PAUSE,
    SAFEPOINT,
    CONCURRENT_GC,
    APPLICATION_OR_SCHEDULER,
    UNKNOWN
}
