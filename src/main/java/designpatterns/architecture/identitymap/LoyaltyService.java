package designpatterns.architecture.identitymap;

/** Fidelidade: carrega o cliente pelo id, credita os pontos da compra e salva. */
public final class LoyaltyService {

    private final CustomerFinder customers;

    public LoyaltyService(CustomerFinder customers) {
        this.customers = customers;
    }

    public Customer credit(String customerId, int points) {
        Customer c = customers.find(customerId);
        c.addPoints(points);
        customers.save(c);
        return c;
    }
}
