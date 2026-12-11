package dev.gclab.allocation;

public enum Lifetime {
    /** Allocated and immediately discarded. */
    TEMPORARY,
    /** Kept in a small ring buffer. */
    SHORT,
    /** Kept for a configured number of cycles, then dropped. */
    MEDIUM,
    /** Kept for many cycles so the object can be promoted. */
    LONG,
    /** Retained for the whole experiment. */
    PINNED
}
