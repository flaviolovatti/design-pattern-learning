package designpatterns.architecture.domainevents.after;

import designpatterns.architecture.domainevents.Sample;
import designpatterns.architecture.domainevents.Store;

/** Carrega e salva o agregado. Salvar grava o status; os eventos ficam com o agregado até alguém puxá-los. */
public final class OrderRepository {

    private final Store.Database db;

    public OrderRepository(Store.Database db) {
        this.db = db;
    }

    public Order load(String id) {
        Sample.OrderData o = Sample.order(id);
        return new Order(id, o.customer(), o.totalCents(), db.status(id));
    }

    public void save(Order order) {
        db.update(order.id(), order.status());
    }
}
