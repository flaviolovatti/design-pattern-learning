package designpatterns.architecture.unitofwork.before;

import designpatterns.architecture.unitofwork.Database;

import java.util.Map;

/** Grava o cabeçalho do pedido. Cada método é uma escrita, e cada escrita vale na hora. */
public final class OrderRepository {

    private final Database db;

    public OrderRepository(Database db) {
        this.db = db;
    }

    public void insert(String id, String customer) {
        db.insert("orders", id, Map.of("customer", customer, "status", "ABERTO", "total_cents", 0L));
    }

    public void updateTotal(String id, long totalCents) {
        db.update("orders", id, Map.of("total_cents", totalCents));
    }

    public void updateStatus(String id, String status) {
        db.update("orders", id, Map.of("status", status));
    }
}
