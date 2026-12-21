package designpatterns.architecture.domainevents.after;

/** O pedido foi cancelado; {@code wasPaid} diz se havia pagamento a desfazer. */
public final class OrderCancelled implements DomainEvent {

    private final String orderId;
    private final long totalCents;
    private final boolean wasPaid;

    public OrderCancelled(String orderId, long totalCents, boolean wasPaid) {
        this.orderId = orderId;
        this.totalCents = totalCents;
        this.wasPaid = wasPaid;
    }

    @Override
    public String orderId() { return orderId; }
    public long totalCents() { return totalCents; }
    public boolean wasPaid() { return wasPaid; }
}
