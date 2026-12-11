package dev.gclab.report;

import dev.gclab.data.ProductFactory;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ReportMemoryUsageTest {
    @Test
    void naiveReportIsDeterministic() {
        ProductFactory factory = new ProductFactory(15, 32);
        ReportSummary first = new NaiveReportService(factory).generate(30);
        ReportSummary second = new NaiveReportService(factory).generate(30);
        assertThat(first).isEqualTo(second);
        assertThat(first.orderCount()).isEqualTo(30);
        assertThat(first.totalAmount().signum()).isPositive();
    }
}
