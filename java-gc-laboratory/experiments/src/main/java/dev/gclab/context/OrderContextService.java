package dev.gclab.context;

/**
 * Request context stored in a single long-lived ThreadLocal.
 * The baseline does not remove the value after the request, so the worker thread
 * keeps the last context and can expose it to the next request on the same thread.
 */
public final class OrderContextService {
    static final ThreadLocal<OrderContext> CONTEXT = new ThreadLocal<>();
    private final int payloadBytes;

    public OrderContextService(int payloadBytes) {
        this.payloadBytes = payloadBytes;
    }

    public String handle(String orderId) {
        OrderContext previous = CONTEXT.get();
        String leaked = previous == null ? null : previous.orderId();
        CONTEXT.set(new OrderContext(orderId, new byte[payloadBytes]));
        if (orderId.startsWith("fail-")) {
            throw new IllegalStateException("processing failed for " + orderId);
        }
        return leaked;
    }

    public OrderContext current() {
        return CONTEXT.get();
    }

    public static void resetForTests() {
        CONTEXT.remove();
    }
}
