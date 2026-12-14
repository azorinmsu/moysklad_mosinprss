package dev.gclab.report;

import dev.gclab.data.ProductFactory;
import dev.gclab.domain.Product;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

public final class OptimizedReportGenerator {
    private final ProductFactory factory;

    public OptimizedReportGenerator(ProductFactory factory) {
        this.factory = factory;
    }

    public ReportSummary generate(int orderCount) {
        if (orderCount < 0) {
            throw new IllegalArgumentException("orderCount must be non-negative");
        }
        BigDecimal total = BigDecimal.ZERO;
        Set<String> skus = new HashSet<>();
        long checksum = 16L * orderCount;
        for (int i = 0; i < orderCount; i++) {
            Product product = factory.create(i);
            String sku = product.sku();
            BigDecimal orderTotal = product.price().multiply(BigDecimal.valueOf(1 + (i % 5)));
            total = total.add(orderTotal);
            skus.add(sku);
            checksum += 6L + digitCount(i) + sku.length() + orderTotal.toString().length();
        }
        return new ReportSummary(orderCount, total, skus.size(), checksum);
    }

    private static int digitCount(int value) {
        int digits = 1;
        int current = value;
        while (current >= 10) {
            current /= 10;
            digits++;
        }
        return digits;
    }
}
