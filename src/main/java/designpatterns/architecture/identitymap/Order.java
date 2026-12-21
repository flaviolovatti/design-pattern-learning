package designpatterns.architecture.identitymap;

/** Pedido com a referência ao cliente carregada pelo OrderMapper. */
public final class Order {

    private final String id;
    private final Customer customer;
    private final long totalCents;
    private String shipTo;

    public Order(String id, Customer customer, long totalCents, String shipTo) {
        this.id = id;
        this.customer = customer;
        this.totalCents = totalCents;
        this.shipTo = shipTo;
    }

    public void shipTo(String address) {
        shipTo = address;
    }

    public String id() { return id; }
    public Customer customer() { return customer; }
    public long totalCents() { return totalCents; }
    public String shipTo() { return shipTo; }
}
