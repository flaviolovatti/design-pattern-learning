package designpatterns.architecture.repository.modern;

import designpatterns.architecture.repository.Database;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Moderno: o agregado como record imutável com versão, e um repositório cujo save
 * diz se gravou ou se alguém gravou antes (trava otimista), em vez de sobrescrever em silêncio.
 */
public final class Orders {

    private Orders() {
    }

    public enum Status { PAGO, ENVIADO, CANCELADO }

    public record Item(String sku, int qty, long priceCents) { }

    /** Cada mudança devolve um pedido novo; a versão é a do momento em que foi lido. */
    public record Order(String id, String customer, Status status, List<Item> items, String address, long version) {

        public Order {
            items = List.copyOf(items);
        }

        public Order cancel() {
            if (status == Status.ENVIADO) {
                throw new IllegalStateException(id + " já foi enviado: abra uma devolução");
            }
            return new Order(id, customer, Status.CANCELADO, items, address, version);
        }

        public Order withAddress(String newAddress) {
            if (status != Status.PAGO) {
                throw new IllegalStateException(id + " está " + status + ": endereço não pode mudar");
            }
            return new Order(id, customer, status, items, newAddress, version);
        }

        public long totalCents() {
            return items.stream().mapToLong(i -> i.qty() * i.priceCents()).sum();
        }
    }

    public sealed interface SaveResult {
        record Saved(Order order) implements SaveResult { }

        record Conflict(String id, long expectedVersion, long actualVersion) implements SaveResult { }
    }

    public interface OrderRepository {
        Optional<Order> findById(String id);

        SaveResult save(Order order);
    }

    /** UPDATE ... WHERE id = ? AND version = ?: se nenhuma linha mudou, alguém gravou antes. */
    public static final class DbOrders implements OrderRepository {
        private final Database db;

        public DbOrders(Database db) {
            this.db = db;
        }

        @Override
        public Optional<Order> findById(String id) {
            List<Map<String, Object>> rows = db.select("orders", "id = '" + id + "'", r -> r.get("id").equals(id));
            if (rows.isEmpty()) {
                return Optional.empty();
            }
            Map<String, Object> r = rows.get(0);
            List<Item> items = db.select("order_items", "order_id = '" + id + "'", x -> x.get("order_id").equals(id)).stream()
                    .map(x -> new Item((String) x.get("sku"), (Integer) x.get("qty"), (Long) x.get("price_cents")))
                    .collect(Collectors.toList());
            return Optional.of(new Order(id, (String) r.get("customer"), Status.valueOf((String) r.get("status")),
                    items, (String) r.get("address"), (Long) r.get("version")));
        }

        @Override
        public SaveResult save(Order o) {
            long next = o.version() + 1;
            int n = db.update("orders", "id = '" + o.id() + "' AND version = " + o.version(),
                    r -> r.get("id").equals(o.id()) && r.get("version").equals(o.version()),
                    Map.of("status", o.status().name(), "address", o.address(), "total_cents", o.totalCents(), "version", next));
            if (n == 1) {
                return new SaveResult.Saved(new Order(o.id(), o.customer(), o.status(), o.items(), o.address(), next));
            }
            long actual = db.select("orders", "id = '" + o.id() + "'", r -> r.get("id").equals(o.id())).stream()
                    .map(r -> (Long) r.get("version")).findFirst().orElse(-1L);
            return new SaveResult.Conflict(o.id(), o.version(), actual);
        }
    }

    /** Uso típico: em conflito, relê e reaplica a intenção (não a linha antiga). */
    public static SaveResult retrying(OrderRepository repo, String id, java.util.function.UnaryOperator<Order> change) {
        SaveResult result;
        int attempts = 0;
        do {
            Order fresh = repo.findById(id).orElseThrow();
            result = repo.save(change.apply(fresh));
            attempts++;
        } while (result instanceof SaveResult.Conflict && attempts < 3);
        return result;
    }
}
