package designpatterns.architecture.aggregate.after;

/** Agregado Fidelidade, um por cliente: 1 ponto por real pago. */
public final class LoyaltyAccount {

    private final CustomerId customer;
    private int points;

    public LoyaltyAccount(CustomerId customer) {
        this.customer = customer;
    }

    public void credit(Money paid) {
        points += (int) (paid.cents() / 100);
    }

    public CustomerId customer() {
        return customer;
    }

    public int points() {
        return points;
    }
}
