package dev.gclab.app.config;

import dev.gclab.cache.BoundedProductCache;
import dev.gclab.cache.ProductCache;
import dev.gclab.context.OrderContextService;
import dev.gclab.data.EmulatedProductRepository;
import dev.gclab.data.ProductRepository;
import dev.gclab.monitor.PauseMonitor;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.lang.management.ManagementFactory;

@Configuration
@EnableConfigurationProperties(LabProperties.class)
public class LabConfiguration {
    @Bean
    ProductRepository productRepository(LabProperties properties) {
        return new EmulatedProductRepository(properties.getProductSeed(), properties.getPayloadBytes(),
                properties.getRepositoryDelayNanos());
    }

    @Bean
    ProductCache productCache(ProductRepository productRepository) {
        return new BoundedProductCache(productRepository, 1_000);
    }

    @Bean
    OrderContextService orderContextService(LabProperties properties) {
        return new OrderContextService(properties.getContextBytes());
    }

    @Bean(destroyMethod = "close")
    PauseMonitor pauseMonitor(MeterRegistry registry) {
        PauseMonitor monitor = new PauseMonitor();
        Gauge.builder("lab.pause.samples", monitor, value -> value.samples().size())
                .description("Execution delays observed by PauseMonitor")
                .register(registry);
        Gauge.builder("lab.process.rss.kb", MemoryRss.INSTANCE, MemoryRss::rssKilobytes)
                .description("Process VmRSS in kilobytes when /proc is available")
                .register(registry);
        ManagementFactory.getGarbageCollectorMXBeans().forEach(bean ->
                Gauge.builder("lab.gc.collection.count", bean, b -> b.getCollectionCount() < 0 ? Double.NaN : b.getCollectionCount())
                        .tag("gc", bean.getName())
                        .register(registry));
        monitor.start();
        return monitor;
    }

    enum MemoryRss {
        INSTANCE;

        double rssKilobytes() {
            long value = dev.gclab.nativemem.MemoryBeans.rssKilobytes();
            return value < 0 ? Double.NaN : value;
        }
    }
}
