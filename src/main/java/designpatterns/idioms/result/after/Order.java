package designpatterns.idioms.result.after;

/** Pedido confirmado e pago. */
public final class Order {

    private final String id;
    private final long totalCents;
    private final String transaction;

    public Order(String id, long totalCents, String transaction) {
        this.id = id;
        this.totalCents = totalCents;
        this.transaction = transaction;
    }

    public String id() { return id; }

    public long totalCents() { return totalCents; }

    public String transaction() { return transaction; }
}
