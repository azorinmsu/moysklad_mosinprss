package dev.gclab.production;

import dev.gclab.data.ProductRepository;
import dev.gclab.domain.Product;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Combined workload used by task 10. Business totals are deterministic.
 * Resource usage of this baseline is intentionally poor.
 */
public final class ProductionOrderPipeline implements AutoCloseable {
    private final ProductRepository repository;
    private final Map<UUID, Product> products = new ConcurrentHashMap<>();
    private final List<byte[]> retainedReports = new ArrayList<>();
    private static final ThreadLocal<byte[]> CONTEXT = new ThreadLocal<>();
    private final List<Thread> workers = new ArrayList<>();

    public ProductionOrderPipeline(ProductRepository repository) {
        this.repository = repository;
    }

    public BigDecimal handle(UUID productId, int quantity) {
        CONTEXT.set(new byte[32 * 1024]);
        Product product = products.computeIfAbsent(productId, repository::findById);
        synchronized (retainedReports) {
            retainedReports.add(new byte[8 * 1024]);
        }
        Thread worker = new Thread(() -> product.sku().length(), "prod-" + productId);
        worker.setDaemon(true);
        worker.start();
        synchronized (workers) {
            workers.add(worker);
        }
        try {
            worker.join(50);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
        return product.price().multiply(BigDecimal.valueOf(quantity));
    }

    public int cachedProducts() {
        return products.size();
    }

    public int retainedReportBuffers() {
        synchronized (retainedReports) {
            return retainedReports.size();
        }
    }

    public int startedWorkers() {
        synchronized (workers) {
            return workers.size();
        }
    }

    public byte[] currentContext() {
        return CONTEXT.get();
    }

    public static void resetContextForTests() {
        CONTEXT.remove();
    }

    @Override
    public void close() {
        synchronized (workers) {
            for (Thread worker : workers) {
                worker.interrupt();
            }
            workers.clear();
        }
    }
}
