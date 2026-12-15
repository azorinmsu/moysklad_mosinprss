package dev.gclab.support;

/**
 * Outcome of a JVM experiment.
 * INCONCLUSIVE means the harness finished but the hypothesis was not confirmed.
 * It must not be treated as a successful confirmation.
 */
public enum ExperimentStatus {
    PASS,
    FAIL,
    INCONCLUSIVE,
    UNSUPPORTED
}
