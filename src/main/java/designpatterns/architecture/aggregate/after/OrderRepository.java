package designpatterns.architecture.aggregate.after;

import java.util.LinkedHashMap;
import java.util.Map;

import designpatterns.architecture.aggregate.Database;

/** Um repositório por agregado, e só para a raiz: não existe OrderLineRepository. */
public final class OrderRepository {

    private final Database db;
    private final Map<OrderId, Order> rows = new LinkedHashMap<>();

    public OrderRepository(Database db) {
        this.db = db;
    }

    /** Carrega o agregado inteiro e só ele: a raiz e as suas linhas. */
    public Order load(OrderId id) {
        Order o = rows.get(id);
        if (o == null) {
            throw new IllegalArgumentException("pedido não encontrado: " + id);
        }
        db.read(1 + o.linhas().size());
        return o;
    }

    /** Grava o agregado inteiro e trava uma linha: a da raiz. */
    public void save(Order o) {
        db.lock("orders/" + o.id());
        rows.put(o.id(), o);
        o.markSaved();
    }
}
