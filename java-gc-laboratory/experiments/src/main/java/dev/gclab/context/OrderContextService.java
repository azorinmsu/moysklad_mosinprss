package dev.gclab.context;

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
        try {
            if (orderId.startsWith("fail-")) {
                throw new IllegalStateException("processing failed for " + orderId);
            }
            return leaked;
        } finally {
            CONTEXT.remove();
        }
    }

    public OrderContext current() {
        return CONTEXT.get();
    }

    public static void resetForTests() {
        CONTEXT.remove();
    }
}
