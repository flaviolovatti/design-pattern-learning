package designpatterns.architecture.identitymap;

import java.util.List;
import java.util.Map;

/**
 * Carrega pedidos e, para cada um, pede o cliente ao CustomerFinder. É aqui que o mesmo cliente
 * passa a ser carregado várias vezes: um pedido, uma busca de cliente.
 */
public final class OrderMapper {

    private final Database db;
    private final CustomerFinder customers;

    public OrderMapper(Database db, CustomerFinder customers) {
        this.db = db;
        this.customers = customers;
    }

    public Order find(String id) {
        return toOrder(db.select("orders", "id = '" + id + "'", r -> r.get("id").equals(id)).get(0));
    }

    public List<Order> recentOf(String customerId) {
        return db.select("orders", "customer = '" + customerId + "'", r -> r.get("customer").equals(customerId))
                .stream().map(this::toOrder).toList();
    }

    private Order toOrder(Map<String, Object> r) {
        return new Order((String) r.get("id"), customers.find((String) r.get("customer")),
                (Long) r.get("total_cents"), (String) r.get("ship_to"));
    }
}
