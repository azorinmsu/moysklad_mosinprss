package dev.gclab.allocopt;

public final class AllocationBudgets {
    /**
     * Prepared scenario only. Optimized allocated bytes must stay at or below this
     * fraction of the inefficient implementation. Not a universal threshold.
     */
    public static final double MAX_OPTIMIZED_TO_BASELINE_RATIO = 0.70;

    private AllocationBudgets() {
    }
}
