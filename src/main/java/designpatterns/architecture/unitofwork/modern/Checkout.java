package designpatterns.architecture.unitofwork.modern;

import designpatterns.architecture.unitofwork.Database;
import designpatterns.architecture.unitofwork.DbException;
import designpatterns.architecture.unitofwork.Mailer;
import designpatterns.architecture.unitofwork.Sample.Line;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Moderno: as mudanças são dados (Insert | Update | Delete, selados), acumulados enquanto a regra roda,
 * e só viram SQL dentro de {@link #inTransaction}. O resultado também é selado (Committed | RolledBack),
 * e efeitos externos, como o e-mail, ficam para depois do COMMIT.
 */
public final class Checkout {

    private Checkout() {
    }

    private static final List<String> TABLE_ORDER = List.of("orders", "order_items", "stock", "loyalty", "carts");

    public sealed interface Change {
        String table();

        String id();
    }

    public record Insert(String table, String id, Map<String, Object> row) implements Change {
        public Insert {
            row = Map.copyOf(row);
        }
    }

    public record Update(String table, String id, Map<String, Object> changes) implements Change {
        public Update {
            changes = Map.copyOf(changes);
        }
    }

    public record Delete(String table, String id) implements Change { }

    public sealed interface TxResult {
        record Committed(List<Change> applied) implements TxResult { }

        /** reachedDatabase: false quando a regra recusou antes de qualquer BEGIN. */
        record RolledBack(String reason, List<Change> discarded, boolean reachedDatabase) implements TxResult { }
    }

    /** O que o corpo da transação enxerga: leituras (já com as mudanças pendentes) e o registro de mudanças. */
    public static final class Work {
        private final Database db;
        private final Map<String, Change> changes = new LinkedHashMap<>();
        private final List<Runnable> afterCommit = new ArrayList<>();

        private Work(Database db) {
            this.db = db;
        }

        public Optional<Map<String, Object>> read(String table, String id) {
            Change pending = changes.get(table + "/" + id);
            return switch (pending) {
                case null -> db.find(table, id);
                case Insert i -> Optional.of(i.row());
                case Delete d -> Optional.empty();
                case Update u -> db.find(table, id).map(r -> merge(r, u.changes()));
            };
        }

        public void insert(String table, String id, Map<String, Object> row) {
            changes.put(table + "/" + id, new Insert(table, id, row));
        }

        /** Duas mudanças no mesmo objeto viram uma: o resultado é sempre uma escrita por linha. */
        public void update(String table, String id, Map<String, Object> cols) {
            String k = table + "/" + id;
            Change merged = switch (changes.get(k)) {
                case null -> new Update(table, id, cols);
                case Insert i -> new Insert(table, id, merge(i.row(), cols));
                case Update u -> new Update(table, id, merge(u.changes(), cols));
                case Delete d -> throw new IllegalStateException(k + " já foi removido nesta transação");
            };
            changes.put(k, merged);
        }

        public void delete(String table, String id) {
            String k = table + "/" + id;
            if (changes.get(k) instanceof Insert) {
                changes.remove(k);
            } else {
                changes.put(k, new Delete(table, id));
            }
        }

        public void afterCommit(Runnable effect) {
            afterCommit.add(effect);
        }

        /** INSERTs do pai para o filho, depois UPDATEs, depois DELETEs do filho para o pai. */
        private List<Change> plan() {
            Comparator<Change> order = Comparator.comparingInt((Change c) -> switch (c) {
                case Insert i -> TABLE_ORDER.indexOf(i.table());
                case Update u -> 100 + TABLE_ORDER.indexOf(u.table());
                case Delete d -> 300 - TABLE_ORDER.indexOf(d.table());
            });
            return changes.values().stream().sorted(order).toList();
        }

        private static Map<String, Object> merge(Map<String, Object> base, Map<String, Object> extra) {
            Map<String, Object> m = new LinkedHashMap<>(base);
            m.putAll(extra);
            return m;
        }
    }

    /** Roda a regra, e só então abre a transação e aplica o plano. Falhou? ROLLBACK, e os efeitos não rodam. */
    public static TxResult inTransaction(Database db, Consumer<Work> body) {
        Work work = new Work(db);
        try {
            body.accept(work);
        } catch (IllegalStateException e) {
            return new TxResult.RolledBack(e.getMessage(), work.plan(), false);
        }
        List<Change> plan = work.plan();
        db.begin();
        try {
            for (Change c : plan) {
                switch (c) {
                    case Insert i -> db.insert(i.table(), i.id(), i.row());
                    case Update u -> db.update(u.table(), u.id(), u.changes());
                    case Delete d -> db.delete(d.table(), d.id());
                }
            }
            db.commit();
        } catch (DbException e) {
            db.rollback();
            return new TxResult.RolledBack(e.getMessage(), plan, true);
        }
        work.afterCommit.forEach(Runnable::run);
        return new TxResult.Committed(plan);
    }

    record Stock(String sku, int qty) {
        Stock take(int n) {
            if (n > qty) {
                throw new IllegalStateException(sku + " tem " + qty + ", o pedido pede " + n);
            }
            return new Stock(sku, qty - n);
        }
    }

    /** O fechamento do pedido como uma função: a regra declara mudanças, o inTransaction cuida do resto. */
    public static TxResult close(Database db, Mailer mailer, String customer, String orderId, List<Line> lines) {
        return inTransaction(db, tx -> {
            long total = lines.stream().mapToLong(Line::subtotal).sum();
            tx.insert("orders", orderId, Map.of("customer", customer, "status", "FECHADO", "total_cents", total));
            for (Line l : lines) {
                tx.insert("order_items", orderId + "/" + l.sku(),
                        Map.of("order_id", orderId, "sku", l.sku(), "qty", l.qty(), "price_cents", l.priceCents()));
            }
            for (Line l : lines) {
                Stock s = tx.read("stock", l.sku()).map(r -> new Stock(l.sku(), (Integer) r.get("qty"))).orElseThrow();
                tx.update("stock", l.sku(), Map.of("qty", s.take(l.qty()).qty()));
            }
            int points = (Integer) tx.read("loyalty", customer).orElseThrow().get("points");
            tx.update("loyalty", customer, Map.of("points", points + (int) (total / 100)));
            tx.delete("carts", customer);
            tx.afterCommit(() -> mailer.send(customer, "Pedido " + orderId + " confirmado"));
        });
    }

    public static String describe(Change c) {
        return switch (c) {
            case Insert i -> "Insert " + i.table() + " " + i.id();
            case Update u -> "Update " + u.table() + " " + u.id() + " " + u.changes();
            case Delete d -> "Delete " + d.table() + " " + d.id();
        };
    }
}
