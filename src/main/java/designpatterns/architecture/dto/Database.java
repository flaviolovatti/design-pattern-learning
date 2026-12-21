package designpatterns.architecture.dto;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * O banco de mentira da demo: guarda as entidades já montadas e registra cada consulta,
 * para a demo contar quantas idas ao banco cada resposta da API custou.
 */
public final class Database {

    private final Map<String, Product> products = new LinkedHashMap<>();
    private final Map<String, Customer> customers = new LinkedHashMap<>();
    private final Map<String, Order> orders = new LinkedHashMap<>();
    private final Map<String, List<OrderItem>> items = new LinkedHashMap<>();
    private final Map<String, Tracking> trackings = new LinkedHashMap<>();
    private final List<String> log = new ArrayList<>();

    // ---------- carga (Sample) ----------
    void put(Product p) { products.put(p.sku(), p); }
    void put(Customer c) { customers.put(c.id(), c); }
    void put(Order o, List<OrderItem> its) { orders.put(o.id(), o); items.put(o.id(), its); }
    void put(Tracking t) { trackings.put(t.orderId(), t); }

    // ---------- consultas ----------
    public Order orderById(String id) {
        log.add("SELECT * FROM orders JOIN customers ON ... WHERE orders.id = '" + id + "'");
        return orders.get(id);
    }

    public List<Order> ordersOf(String customerId) {
        log.add("SELECT * FROM orders JOIN customers ON ... WHERE customer_id = '" + customerId + "'");
        return orders.values().stream().filter(o -> o.customer().id().equals(customerId)).toList();
    }

    public List<OrderItem> itemsOf(String orderId) {
        log.add("SELECT * FROM order_items WHERE order_id = '" + orderId + "'");
        return items.getOrDefault(orderId, List.of());
    }

    public Product product(String sku) {
        log.add("SELECT * FROM products WHERE sku = '" + sku + "'");
        return products.get(sku);
    }

    public Map<String, Product> productsIn(Collection<String> skus) {
        log.add("SELECT * FROM products WHERE sku IN (" + skus.size() + " skus)");
        Map<String, Product> out = new LinkedHashMap<>();
        skus.forEach(s -> out.put(s, products.get(s)));
        return out;
    }

    public Optional<Tracking> trackingOf(String orderId) {
        log.add("SELECT * FROM trackings WHERE order_id = '" + orderId + "'");
        return Optional.ofNullable(trackings.get(orderId));
    }

    public Map<String, Tracking> trackingsOf(Collection<String> orderIds) {
        log.add("SELECT * FROM trackings WHERE order_id IN (" + orderIds.size() + " ids)");
        Map<String, Tracking> out = new LinkedHashMap<>();
        orderIds.forEach(id -> Optional.ofNullable(trackings.get(id)).ifPresent(t -> out.put(id, t)));
        return out;
    }

    public Customer customer(String id) {
        log.add("SELECT * FROM customers WHERE id = '" + id + "'");
        return customers.get(id);
    }

    public void insert(Order o) {
        log.add("INSERT INTO orders (id, status, discount_cents, total_cents, ...) VALUES ('" + o.id() + "', '"
                + o.status() + "', " + o.discountCents() + ", " + o.totalCents() + ", ...)");
        orders.put(o.id(), o);
    }

    public int queries() { return log.size(); }
    public List<String> log() { return List.copyOf(log); }
    public void resetStats() { log.clear(); }
}
