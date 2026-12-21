package designpatterns.architecture.identitymap;

/** Antifraude: entrega num endereço diferente do cadastro vai para revisão manual. */
public final class FraudCheck {

    public record Check(Customer seen, boolean approved, String reason) { }

    private final CustomerFinder customers;

    public FraudCheck(CustomerFinder customers) {
        this.customers = customers;
    }

    public Check check(Order order) {
        Customer c = customers.find(order.customer().id());
        if (c.address().equals(order.shipTo())) {
            return new Check(c, true, "aprovado: entrega no endereço do cadastro");
        }
        return new Check(c, false, "revisão manual: entrega em " + order.shipTo() + ", cadastro diz " + c.address());
    }
}
