package dev.gclab.production;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import dev.gclab.data.ProductRepository;
import dev.gclab.domain.Product;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public final class ProductionOrderPipeline implements AutoCloseable {
    private static final int MAX_CACHED_PRODUCTS = 8;
    private static final int MAX_RETAINED_REPORTS = 8;
    private static final int WORKER_POOL_SIZE = 2;

    private final ProductRepository repository;
    private final Cache<UUID, Product> products = Caffeine.newBuilder()
            .maximumSize(MAX_CACHED_PRODUCTS)
            .build();
    private final Deque<byte[]> retainedReports = new ArrayDeque<>(MAX_RETAINED_REPORTS);
    private static final ThreadLocal<byte[]> CONTEXT = new ThreadLocal<>();
    private final AtomicInteger startedWorkers = new AtomicInteger();
    private final ExecutorService executor = Executors.newFixedThreadPool(WORKER_POOL_SIZE, runnable -> {
        Thread worker = new Thread(runnable, "prod-worker-" + startedWorkers.incrementAndGet());
        worker.setDaemon(true);
        return worker;
    });

    public ProductionOrderPipeline(ProductRepository repository) {
        this.repository = repository;
    }

    public BigDecimal handle(UUID productId, int quantity) {
        CONTEXT.set(new byte[32 * 1024]);
        try {
            Product product = products.get(productId, repository::findById);
            synchronized (retainedReports) {
                while (retainedReports.size() >= MAX_RETAINED_REPORTS) {
                    retainedReports.pollFirst();
                }
                retainedReports.addLast(new byte[8 * 1024]);
            }
            try {
                executor.submit(() -> product.sku().length()).get();
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            } catch (ExecutionException exception) {
                throw new IllegalStateException("worker failed", exception.getCause());
            }
            return product.price().multiply(BigDecimal.valueOf(quantity));
        } finally {
            CONTEXT.remove();
        }
    }

    public int cachedProducts() {
        products.cleanUp();
        return products.asMap().size();
    }

    public int retainedReportBuffers() {
        synchronized (retainedReports) {
            return retainedReports.size();
        }
    }

    public int startedWorkers() {
        return startedWorkers.get();
    }

    public byte[] currentContext() {
        return CONTEXT.get();
    }

    public static void resetContextForTests() {
        CONTEXT.remove();
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}
