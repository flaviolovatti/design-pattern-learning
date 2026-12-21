package designpatterns.architecture.domainevents.after;

/** O pedido foi pago. Imutável: os campos são finais e não há setters. */
public final class OrderPaid implements DomainEvent {

    private final String orderId;
    private final String customer;
    private final long totalCents;
    private final String channel;

    public OrderPaid(String orderId, String customer, long totalCents, String channel) {
        this.orderId = orderId;
        this.customer = customer;
        this.totalCents = totalCents;
        this.channel = channel;
    }

    @Override
    public String orderId() { return orderId; }
    public String customer() { return customer; }
    public long totalCents() { return totalCents; }
    public String channel() { return channel; }

    @Override
    public String toString() {
        return "OrderPaid(" + orderId + ", " + channel + ")";
    }
}
