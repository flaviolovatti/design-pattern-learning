package designpatterns.architecture.aggregate.after;

import java.util.HashMap;
import java.util.Map;

import designpatterns.architecture.aggregate.Database;

/**
 * Consumidor de OrderPaid. Cada reação é outra transação, num agregado diferente: reserva o estoque,
 * credita a fidelidade ou, se o estoque não der, pede o estorno ao pedido. Consistência eventual entre agregados.
 */
public final class OrderPaidHandler {

    private final Database db;
    private final OrderApplicationService orders;
    private final Map<ProductId, Inventory> inventories;
    private final Map<CustomerId, LoyaltyAccount> loyalty = new HashMap<>();
    private int reserved;
    private int refunded;

    public OrderPaidHandler(Database db, OrderApplicationService orders, Map<ProductId, Inventory> inventories) {
        this.db = db;
        this.orders = orders;
        this.inventories = inventories;
    }

    public void on(OrderEvent.OrderPaid e) {
        db.begin("estoque " + e.order());
        boolean ok = e.lines().stream().allMatch(l -> inventories.get(l.product()).available() >= l.quantity());
        for (Order.Line l : e.lines()) {
            db.lock("inventory/" + l.product());
            if (ok) {
                inventories.get(l.product()).reservar(e.order(), l.quantity());
            }
        }
        db.commit();
        if (ok) {
            reserved++;
            db.begin("fidelidade " + e.customer());
            db.lock("loyalty/" + e.customer());
            loyalty.computeIfAbsent(e.customer(), LoyaltyAccount::new).credit(e.total());
            db.commit();
        } else {
            refunded++;
            orders.estornar(e.order(), "estoque insuficiente");
        }
    }

    public int reserved() {
        return reserved;
    }

    public int refunded() {
        return refunded;
    }

    public int accountsCredited() {
        return loyalty.size();
    }
}
