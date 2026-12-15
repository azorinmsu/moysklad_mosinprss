package dev.gclab.report;

import java.math.BigDecimal;

public record ReportSummary(int orderCount, BigDecimal totalAmount, int distinctSkus, long checksum) {
}
