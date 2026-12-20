package designpatterns.architecture.repository.after;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Implementação em memória, para testes e protótipos. Guarda cópias, como o banco:
 * sem isso, mudar um pedido carregado mudaria o "banco" sem save(), e o teste passaria por engano.
 */
public final class InMemoryOrderRepository implements OrderRepository {

    private final Map<String, Order> store = new LinkedHashMap<>();

    @Override
    public Optional<Order> findById(String id) {
        return Optional.ofNullable(store.get(id)).map(InMemoryOrderRepository::copy);
    }

    @Override
    public List<Order> ordersOf(String customer) {
        return store.values().stream().filter(o -> o.customer().equals(customer))
                .sorted(Comparator.comparing(Order::id)).map(InMemoryOrderRepository::copy).toList();
    }

    @Override
    public long revenueCents() {
        return store.values().stream().filter(o -> o.status() != Order.Status.CANCELADO).mapToLong(Order::totalCents).sum();
    }

    @Override
    public void save(Order order) {
        store.put(order.id(), copy(order));
    }

    private static Order copy(Order o) {
        return new Order(o.id(), o.customer(), o.status(), o.items(), o.address());
    }
}
