package designpatterns.principles.srp.after;

import designpatterns.principles.srp.Database;

import java.util.Map;

/** Da persistência (de quem cuida do banco): grava o pedido e a nota. */
public final class OrderStore {

    private final Database db;

    public OrderStore(Database db) {
        this.db = db;
    }

    public void save(Order o, String invoice) {
        db.insert("orders", Map.of("id", o.id(), "total_cents", o.chargedCents()));
        db.insert("invoices", Map.of("order_id", o.id(), "text", invoice));
    }
}
