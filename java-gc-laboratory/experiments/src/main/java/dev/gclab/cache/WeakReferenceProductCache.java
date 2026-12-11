package dev.gclab.cache;

import dev.gclab.data.ProductRepository;
import dev.gclab.domain.Product;

import java.lang.ref.ReferenceQueue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class WeakReferenceProductCache implements ProductCache {
    final ConcurrentHashMap<UUID, KeyedWeakReference<Product>> entries = new ConcurrentHashMap<>();
    final ReferenceQueue<Product> queue = new ReferenceQueue<>();
    final ProductRepository repository;

    public WeakReferenceProductCache(ProductRepository repository) {
        this.repository = repository;
    }

    @Override
    public Product get(UUID id) {
        throw new UnsupportedOperationException(
                "TODO: верните живое значение или заново загрузите товар, если WeakReference очищена");
    }

    @Override
    public void put(UUID id, Product product) {
        throw new UnsupportedOperationException("TODO: сохраните KeyedWeakReference");
    }

    @Override
    public int size() {
        throw new UnsupportedOperationException("TODO: число записей карты");
    }

    @Override
    public long liveValues() {
        throw new UnsupportedOperationException("TODO: число живых значений");
    }

    public long clearedReferences() {
        throw new UnsupportedOperationException("TODO: сколько ссылок снято через ReferenceQueue");
    }

    public void drainReferenceQueue() {
        throw new UnsupportedOperationException(
                "TODO: не удаляйте новую запись, если в очереди оказалась старая ссылка того же ключа");
    }

    @Override
    public CacheStats stats() {
        throw new UnsupportedOperationException("TODO: соберите CacheStats");
    }

    @Override
    public void clear() {
        entries.clear();
    }
}
