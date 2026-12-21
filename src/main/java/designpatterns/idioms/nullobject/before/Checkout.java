package designpatterns.idioms.nullobject.before;

import designpatterns.idioms.nullobject.Closed;
import designpatterns.idioms.nullobject.Sample.OrderData;
import designpatterns.idioms.nullobject.before.Model.Carrier;
import designpatterns.idioms.nullobject.before.Model.Coupon;
import designpatterns.idioms.nullobject.before.Model.Customer;
import designpatterns.idioms.nullobject.before.Model.Metrics;
import designpatterns.idioms.nullobject.before.Model.Store;

/** O checkout do site. Está certo, à custa de um if para cada coisa que pode faltar. */
public final class Checkout {

    /** Checagens de null nesta classe. */
    public static final int NULL_CHECKS = 5;

    private final Store store;
    private final Metrics metrics;   // null nos testes, para não contar nada

    public Checkout(Store store, Metrics metrics) {
        this.store = store;
        this.metrics = metrics;
    }

    public Closed close(OrderData o) {
        Carrier carrier = store.carrierFor(o.region());
        if (carrier == null) {
            throw new IllegalStateException("ainda não entregamos em " + o.region());
        }
        Coupon coupon = store.findCoupon(o.couponCode());
        long discount = 0;
        if (coupon != null) {
            discount = coupon.discountCents(o.subtotalCents());
        }
        long total = o.subtotalCents() - discount + carrier.rateCents();
        long points = 0;
        Customer c = store.findCustomer(o.customerId());
        if (c != null && c.loyalty() != null) {
            points = c.loyalty().pointsFor(total);
            c.loyalty().credit(points);
        }
        if (metrics != null) {
            metrics.increment();
        }
        return new Closed(o.id(), o.subtotalCents(), discount, carrier.rateCents(), total, points,
                Receipt.text(c, coupon, points, total));
    }
}
