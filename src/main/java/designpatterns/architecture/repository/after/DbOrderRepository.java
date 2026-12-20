package designpatterns.architecture.repository.after;

import designpatterns.architecture.repository.Database;
import designpatterns.architecture.repository.after.Order.Item;
import designpatterns.architecture.repository.after.Order.Status;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * O único lugar que conhece tabelas e colunas. O status vai para o banco como Status.name(),
 * então "cancelado" minúsculo não tem como existir.
 */
public final class DbOrderRepository implements OrderRepository {

    private final Database db;

    public DbOrderRepository(Database db) {
        this.db = db;
    }

    @Override
    public Optional<Order> findById(String id) {
        return load(db.select("orders", "id = '" + id + "'", r -> r.get("id").equals(id))).stream().findFirst();
    }

    @Override
    public List<Order> ordersOf(String customer) {
        return load(db.select("orders", "customer = '" + customer + "'", r -> r.get("customer").equals(customer)));
    }

    @Override
    public long revenueCents() {
        return db.select("orders", "status <> 'CANCELADO'", r -> !Status.CANCELADO.name().equals(r.get("status")))
                .stream().mapToLong(r -> (Long) r.get("total_cents")).sum();
    }

    @Override
    public void save(Order order) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("status", order.status().name());
        row.put("total_cents", order.totalCents());
        row.put("address", order.address());
        int n = db.update("orders", "id = '" + order.id() + "'", r -> r.get("id").equals(order.id()), row);
        if (n == 0) {
            row.put("id", order.id());
            row.put("customer", order.customer());
            row.put("version", 1L);
            db.insert("orders", row);
            order.items().forEach(i -> db.insert("order_items", itemRow(order.id(), i)));
        }
    }

    /** Pedidos e itens em duas consultas, qualquer que seja o número de pedidos: sem N+1. */
    private List<Order> load(List<Map<String, Object>> orderRows) {
        if (orderRows.isEmpty()) {
            return List.of();
        }
        Set<Object> ids = orderRows.stream().map(r -> r.get("id")).collect(Collectors.toSet());
        Map<Object, List<Item>> items = db.select("order_items", "order_id IN (" + ids.size() + " ids)",
                        r -> ids.contains(r.get("order_id"))).stream()
                .collect(Collectors.groupingBy(r -> r.get("order_id"),
                        Collectors.mapping(r -> new Item((String) r.get("sku"), (Integer) r.get("qty"), (Long) r.get("price_cents")),
                                Collectors.toList())));
        List<Order> out = new ArrayList<>();
        for (Map<String, Object> r : orderRows) {
            out.add(new Order((String) r.get("id"), (String) r.get("customer"), Status.valueOf((String) r.get("status")),
                    items.getOrDefault(r.get("id"), List.of()), (String) r.get("address")));
        }
        return out;
    }

    private static Map<String, Object> itemRow(String orderId, Item i) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("order_id", orderId);
        row.put("sku", i.sku());
        row.put("qty", i.qty());
        row.put("price_cents", i.priceCents());
        return row;
    }
}
