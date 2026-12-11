package dev.gclab.report;

import dev.gclab.data.ProductFactory;

/**
 * Student implementation entry point for task 4.
 * Produce the same {@link ReportSummary} as {@link NaiveReportService} without retaining every order.
 */
public final class OptimizedReportGenerator {
    private final ProductFactory factory;

    public OptimizedReportGenerator(ProductFactory factory) {
        this.factory = factory;
    }

    public ReportSummary generate(int orderCount) {
        throw new UnsupportedOperationException(
                "TODO: агрегируйте отчёт потоково, не удерживая все заказы и промежуточные строки");
    }
}
