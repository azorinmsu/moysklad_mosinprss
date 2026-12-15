package dev.gclab.gc;

import dev.gclab.support.ExperimentResult;
import dev.gclab.support.ExperimentStatus;
import dev.gclab.support.Jsons;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExperimentResultAggregationTest {
    @Test
    void shouldGenerateComparisonReport() {
        ExperimentResult g1 = sample("g1", 120.0, 8.0);
        ExperimentResult zgc = sample("zgc", 110.0, null);
        String report = ComparisonReport.render(java.util.List.of(g1, zgc));
        assertThat(report).contains("g1").contains("zgc").contains("n/a");
        assertThat(report).doesNotContain("faster");
    }

    private static ExperimentResult sample(String collector, Double throughput, Double pause) {
        ExperimentResult result = new ExperimentResult();
        result.setExperimentId(collector);
        result.setGarbageCollector(collector);
        result.setStatus(ExperimentStatus.PASS);
        result.metric("throughput", throughput);
        result.metric("gcPauseP99Ms", pause);
        return result;
    }
}
