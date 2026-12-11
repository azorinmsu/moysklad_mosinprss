package dev.gclab.cache;

import dev.gclab.data.ProductRepository;
import dev.gclab.domain.Product;

import java.lang.ref.ReferenceQueue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Skeleton for task 7. Keep the fields: acceptance tests clear individual references
 * and then call {@link #drainReferenceQueue()}.
 */
public final class SoftReferenceProductCache implements ProductCache {
    final ConcurrentHashMap<UUID, KeyedSoftReference<Product>> entries = new ConcurrentHashMap<>();
    final ReferenceQueue<Product> queue = new ReferenceQueue<>();
    final ProductRepository repository;

    public SoftReferenceProductCache(ProductRepository repository) {
        this.repository = repository;
    }

    @Override
    public Product get(UUID id) {
        throw new UnsupportedOperationException(
                "TODO: верните живое значение или заново загрузите товар, если SoftReference очищена");
    }

    @Override
    public void put(UUID id, Product product) {
        throw new UnsupportedOperationException("TODO: сохраните KeyedSoftReference в entries и очередь queue");
    }

    @Override
    public int size() {
        throw new UnsupportedOperationException("TODO: число записей карты, включая очищенные ссылки");
    }

    @Override
    public long liveValues() {
        throw new UnsupportedOperationException("TODO: число записей, у которых reference.get() не null");
    }

    public long clearedReferences() {
        throw new UnsupportedOperationException("TODO: сколько ссылок снято через ReferenceQueue");
    }

    public void drainReferenceQueue() {
        throw new UnsupportedOperationException(
                "TODO: удаляйте только ту запись, чья ссылка совпадает с экземпляром из очереди");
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
