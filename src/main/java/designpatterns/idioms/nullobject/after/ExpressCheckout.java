package designpatterns.idioms.nullobject.after;

import designpatterns.idioms.nullobject.Closed;
import designpatterns.idioms.nullobject.Sample.OrderData;

/** A recompra em 1 clique, copiada do checkout como antes. Agora não há nenhum check para esquecer. */
public final class ExpressCheckout {

    /** Checagens de null nesta classe. */
    public static final int NULL_CHECKS = 0;

    private final Store store;

    public ExpressCheckout(Store store) {
        this.store = store;
    }

    public Closed rebuy(OrderData o) {
        Customer c = store.findCustomer(o.customerId());
        Carrier carrier = store.carrierFor(o.region());
        Coupon coupon = store.findCoupon(o.couponCode());
        long discount = coupon.discountCents(o.subtotalCents());
        long total = o.subtotalCents() - discount + carrier.rateCents();
        long points = c.loyalty().pointsFor(total);   // NoLoyalty devolve 0
        c.loyalty().credit(points);
        return new Closed(o.id(), o.subtotalCents(), discount, carrier.rateCents(), total, points,
                Receipt.text(c, coupon, points, total));
    }
}
