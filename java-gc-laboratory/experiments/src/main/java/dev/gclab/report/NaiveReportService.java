package dev.gclab.report;

import dev.gclab.data.ProductFactory;
import dev.gclab.domain.Order;
import dev.gclab.domain.Product;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Builds a report by retaining every product, a second copy of its payload and several string copies.
 * Correct, but the live set grows with the input size.
 */
public final class NaiveReportService {
    private final ProductFactory factory;

    public NaiveReportService(ProductFactory factory) {
        this.factory = factory;
    }

    public ReportSummary generate(int orderCount) {
        List<Product> products = new ArrayList<>(orderCount);
        List<byte[]> payloadCopies = new ArrayList<>(orderCount);
        List<String> lines = new ArrayList<>(orderCount);
        List<String> upper = new ArrayList<>(orderCount);
        List<String> duplicates = new ArrayList<>(orderCount * 12);
        List<BigDecimal> totals = new ArrayList<>(orderCount);
        for (int i = 0; i < orderCount; i++) {
            Product product = factory.create(i);
            products.add(product);
            payloadCopies.add(product.payloadCopy());
            Order order = new Order("ORD-" + i, product.sku(), 1 + (i % 5), product.price());
            String line = order.id() + "," + order.sku() + "," + order.total();
            lines.add(line);
            upper.add(line.toUpperCase(java.util.Locale.ROOT));
            for (int copy = 0; copy < 12; copy++) {
                duplicates.add(new String(line));
            }
            totals.add(order.total());
        }
        BigDecimal total = BigDecimal.ZERO;
        Set<String> skus = new HashSet<>();
        long checksum = 0;
        for (int i = 0; i < products.size(); i++) {
            total = total.add(totals.get(i));
            skus.add(products.get(i).sku());
            checksum += lines.get(i).length();
        }
        checksum += products.size() + lines.size() + upper.size() + payloadCopies.size() + duplicates.size();
        return new ReportSummary(products.size(), total, skus.size(), checksum);
    }
}
