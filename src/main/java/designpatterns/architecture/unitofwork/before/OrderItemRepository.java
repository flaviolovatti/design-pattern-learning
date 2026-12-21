package designpatterns.architecture.unitofwork.before;

import designpatterns.architecture.unitofwork.Database;
import designpatterns.architecture.unitofwork.Sample.Line;

import java.util.Map;

/** Grava um item. O banco exige que o pedido já exista (chave estrangeira). */
public final class OrderItemRepository {

    private final Database db;

    public OrderItemRepository(Database db) {
        this.db = db;
    }

    public void insert(String orderId, Line line) {
        db.insert("order_items", orderId + "/" + line.sku(),
                Map.of("order_id", orderId, "sku", line.sku(), "qty", line.qty(), "price_cents", line.priceCents()));
    }
}
