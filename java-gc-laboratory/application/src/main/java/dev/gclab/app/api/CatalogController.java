package dev.gclab.app.api;

import dev.gclab.app.service.CatalogService;
import dev.gclab.domain.Product;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class CatalogController {
    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/products/{index}")
    public Map<String, Object> product(@PathVariable long index) {
        Product product = catalogService.product(index);
        return Map.of(
                "id", product.id(),
                "sku", product.sku(),
                "price", product.price(),
                "payloadBytes", product.payloadBytes());
    }

    @GetMapping("/tasks/07/products/{index}")
    public Map<String, Object> cachedProduct(@PathVariable long index, @RequestParam(defaultValue = "bounded") String cache) {
        Product product = catalogService.cachedProduct(index, cache);
        return Map.of("sku", product.sku(), "cache", cache, "id", product.id());
    }

    @GetMapping("/tasks/06/categories")
    public Map<String, Object> categories(@RequestParam(defaultValue = "100") int depth,
                                          @RequestParam(defaultValue = "recursive") String mode) {
        return Map.of("depth", depth, "mode", mode, "count", catalogService.traverse(depth, mode));
    }

    @GetMapping("/tasks/10/orders/{index}")
    public Map<String, Object> production(@PathVariable long index, @RequestParam(defaultValue = "1") int quantity) {
        return catalogService.production(index, quantity);
    }

    @org.springframework.web.bind.annotation.PostMapping("/orders")
    public OrderResponse order(@org.springframework.web.bind.annotation.RequestBody OrderRequest request) {
        return catalogService.order(request);
    }

    @GetMapping("/health/live")
    public Map<String, String> live() {
        return Map.of("status", "UP");
    }

    public static UUID unused(long index) {
        return new UUID(0, index);
    }
}
