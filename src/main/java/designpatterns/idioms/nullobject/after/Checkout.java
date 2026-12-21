package designpatterns.idioms.nullobject.after;

import designpatterns.idioms.nullobject.Closed;
import designpatterns.idioms.nullobject.Sample.OrderData;

/** O mesmo checkout, sem nenhum if de null: cupom, cliente, fidelidade e métrica sempre existem. */
public final class Checkout {

    /** Checagens de null nesta classe. */
    public static final int NULL_CHECKS = 0;

    private final Store store;
    private final Metrics metrics;

    public Checkout(Store store, Metrics metrics) {
        this.store = store;
        this.metrics = metrics;
    }

    public Closed close(OrderData o) {
        Carrier carrier = store.carrierFor(o.region());
        Coupon coupon = store.findCoupon(o.couponCode());
        Customer c = store.findCustomer(o.customerId());
        long discount = coupon.discountCents(o.subtotalCents());
        long total = o.subtotalCents() - discount + carrier.rateCents();
        long points = c.loyalty().pointsFor(total);
        c.loyalty().credit(points);
        metrics.increment();
        return new Closed(o.id(), o.subtotalCents(), discount, carrier.rateCents(), total, points,
                Receipt.text(c, coupon, points, total));
    }
}
