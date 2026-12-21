package designpatterns.idioms.nullobject.after;

/** O cliente; o visitante é um cliente de verdade, com nome de exibição e sem fidelidade. */
public final class Customer {

    private static final Customer GUEST = new Customer("—", "visitante", Loyalty.NONE);

    private final String id;
    private final String name;
    private final Loyalty loyalty;

    public Customer(String id, String name, Loyalty loyalty) {
        this.id = id;
        this.name = name;
        this.loyalty = loyalty;
    }

    public static Customer guest() {
        return GUEST;
    }

    public String id() { return id; }
    public String name() { return name; }
    public Loyalty loyalty() { return loyalty; }
}
