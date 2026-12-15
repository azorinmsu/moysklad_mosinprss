package dev.gclab.app.service;

import dev.gclab.app.api.OrderRequest;
import dev.gclab.app.api.OrderResponse;
import dev.gclab.cache.BoundedProductCache;
import dev.gclab.cache.CaffeineProductCache;
import dev.gclab.cache.ProductCache;
import dev.gclab.cache.TtlProductCache;
import dev.gclab.cache.UnboundedProductCache;
import dev.gclab.category.CategoryTreeFactory;
import dev.gclab.category.IterativeCategoryTraversal;
import dev.gclab.category.RecursiveCategoryTraversal;
import dev.gclab.data.ProductRepository;
import dev.gclab.domain.Order;
import dev.gclab.domain.Product;
import dev.gclab.production.ProductionOrderPipeline;
import dev.gclab.report.NaiveReportService;
import dev.gclab.time.SystemLabClock;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class CatalogService {
    private final ProductRepository repository;
    private final ProductCache defaultCache;
    private final ProductionOrderPipeline production;
    private final AtomicLong orders = new AtomicLong();

    public CatalogService(ProductRepository repository, ProductCache defaultCache) {
        this.repository = repository;
        this.defaultCache = defaultCache;
        this.production = new ProductionOrderPipeline(repository);
    }

    public Product product(long index) {
        return repository.findById(repositoryId(index));
    }

    public Product cachedProduct(long index, String cache) {
        return cacheFor(cache).get(repositoryId(index));
    }

    public int traverse(int depth, String mode) {
        int safeDepth = Math.min(Math.max(depth, 1), 5_000);
        var root = CategoryTreeFactory.chain(safeDepth);
        if ("iterative".equals(mode)) {
            try {
                return new IterativeCategoryTraversal().count(root);
            } catch (UnsupportedOperationException exception) {
                return -1;
            }
        }
        return new RecursiveCategoryTraversal().count(root);
    }

    public Map<String, Object> production(long index, int quantity) {
        BigDecimal total = production.handle(repositoryId(index), quantity);
        return Map.of(
                "total", total,
                "cachedProducts", production.cachedProducts(),
                "workers", production.startedWorkers());
    }

    public OrderResponse order(OrderRequest request) {
        long id = orders.incrementAndGet();
        Product product = defaultCache.get(repositoryId(Math.floorMod(request.sku().hashCode(), 10_000)));
        Order order = new Order("ORD-" + id, product.sku(), request.quantity(), product.price());
        return new OrderResponse(order.id(), order.sku(), order.quantity(), order.total());
    }

    public Map<String, Object> report(int count) {
        int safe = Math.min(Math.max(count, 1), 2_000);
        var summary = new NaiveReportService(((dev.gclab.data.EmulatedProductRepository) repository).factory()).generate(safe);
        return Map.of("orders", summary.orderCount(), "total", summary.totalAmount(), "checksum", summary.checksum());
    }

    private java.util.UUID repositoryId(long index) {
        return ((dev.gclab.data.EmulatedProductRepository) repository).factory().idForIndex(index);
    }

    private ProductCache cacheFor(String name) {
        return switch (name) {
            case "unbounded" -> new UnboundedProductCache(repository);
            case "ttl" -> new TtlProductCache(repository, new SystemLabClock(), Duration.ofMinutes(5));
            case "caffeine" -> new CaffeineProductCache(repository, new SystemLabClock(), 500);
            default -> defaultCache;
        };
    }
}
