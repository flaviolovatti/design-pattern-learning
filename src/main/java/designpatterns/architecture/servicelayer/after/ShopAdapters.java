package designpatterns.architecture.servicelayer.after;

import designpatterns.architecture.servicelayer.Shop;
import designpatterns.architecture.servicelayer.Shop.OrderRow;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** Implementa todas as portas sobre o Shop da demo. Numa aplicação real, seriam JDBC, o SDK do gateway, SMTP etc. */
public final class ShopAdapters implements Ports.OrderRepository, Ports.Payments, Ports.Inventory,
        Ports.Notifier, Ports.AuditLog, Ports.Transactions {

    private final Shop shop;

    public ShopAdapters(Shop shop) {
        this.shop = shop;
    }

    @Override
    public Optional<Order> findById(String id) {
        OrderRow r = shop.order(id);
        shop.trace("SELECT * FROM orders WHERE id = '" + id + "'");
        return r == null ? Optional.empty() : Optional.of(toOrder(r));
    }

    @Override
    public List<Order> all() {
        shop.trace("SELECT * FROM orders WHERE status = 'AGUARDANDO_PAGAMENTO'");
        return shop.orders().stream().map(ShopAdapters::toOrder).toList();
    }

    @Override
    public void save(Order o) {
        shop.updateStatus(o.id(), o.status());
    }

    @Override
    public long refund(String orderId) {
        return shop.refund(orderId);
    }

    @Override
    public void release(String orderId, String sku, int units) {
        shop.releaseReservation(orderId);
    }

    @Override
    public void send(String customer, String text) {
        shop.email(customer, text);
    }

    @Override
    public void record(String line) {
        shop.audit(line);
    }

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        shop.begin();
        try {
            T result = work.get();
            shop.commit();
            return result;
        } catch (RuntimeException e) {
            shop.rollback();
            throw e;
        }
    }

    private static Order toOrder(OrderRow r) {
        return new Order(r.id, r.customer, r.sku, r.totalCents, r.hoursOld, r.status, r.reservedUnits);
    }
}
