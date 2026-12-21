package designpatterns.architecture.identitymap;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * Uma requisição de checkout. O código é o mesmo no before e no after: só muda o CustomerFinder.
 * O cliente é carregado três vezes, por três caminhos: pelo pedido, pela fidelidade e pelo antifraude.
 */
public final class CheckoutRequest {

    private CheckoutRequest() {
    }

    public record Outcome(List<Customer> loaded, FraudCheck.Check fraud) {
        /** Quantos objetos Customer diferentes existem para o mesmo cliente nesta requisição. */
        public int distinctObjects() {
            Set<Customer> s = Collections.newSetFromMap(new IdentityHashMap<>());
            s.addAll(loaded);
            return s.size();
        }
    }

    public static Outcome run(Database db, CustomerFinder customers, String orderId, String newAddress, int points) {
        Order order = new OrderMapper(db, customers).find(orderId);       // 1. o pedido traz o cliente
        Customer forAddress = order.customer();
        order.shipTo(newAddress);                                          // "salvar este endereço no cadastro"
        forAddress.changeAddress(newAddress);
        Customer forPoints = new LoyaltyService(customers).credit(forAddress.id(), points);   // 2. fidelidade
        FraudCheck.Check fraud = new FraudCheck(customers).check(order);  // 3. antifraude
        customers.save(forAddress);                                        // fim do checkout
        return new Outcome(List.of(forAddress, forPoints, fraud.seen()), fraud);
    }
}
