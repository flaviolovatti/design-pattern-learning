package designpatterns.architecture.domainevents.after;

import designpatterns.architecture.domainevents.Store;

import java.util.List;

/**
 * O caso de uso, usado pelo app, pelo admin e pelo webhook: carrega, pede ao agregado, salva, confirma,
 * e só depois do commit publica os eventos. Se o commit falha, nenhum efeito acontece.
 */
public final class PayOrder {

    private final Store.Database db;
    private final OrderRepository orders;
    private final EventDispatcher dispatcher;

    public PayOrder(Store.Database db, OrderRepository orders, EventDispatcher dispatcher) {
        this.db = db;
        this.orders = orders;
        this.dispatcher = dispatcher;
    }

    public String pay(String orderId, String channel) {
        return run(orderId, o -> o.pay(channel));
    }

    public String cancel(String orderId) {
        return run(orderId, Order::cancel);
    }

    private String run(String orderId, java.util.function.Consumer<Order> change) {
        db.begin();
        Order order;
        try {
            order = orders.load(orderId);
            change.accept(order);
            orders.save(order);
            db.commit();
        } catch (RuntimeException e) {
            db.rollback();
            return "falhou: " + e.getMessage() + " (nenhum efeito)";
        }
        List<String> failures = dispatcher.dispatch(order.pullEvents());
        return failures.isEmpty() ? order.status().toLowerCase() : order.status().toLowerCase() + ", a refazer: " + failures;
    }
}
