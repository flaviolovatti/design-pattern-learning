package designpatterns.idioms.nullobject.before;

import designpatterns.idioms.nullobject.Closed;
import designpatterns.idioms.nullobject.Sample.OrderData;
import designpatterns.idioms.nullobject.before.Model.Carrier;
import designpatterns.idioms.nullobject.before.Model.Coupon;
import designpatterns.idioms.nullobject.before.Model.Customer;
import designpatterns.idioms.nullobject.before.Model.Store;

/**
 * A recompra em 1 clique do app, escrita meses depois a partir do checkout. Só cliente logado usa,
 * então "o cliente nunca é null". Ninguém lembrou que a fidelidade pode ser.
 */
public final class ExpressCheckout {

    /** Checagens de null nesta classe: duas lembradas, uma esquecida. */
    public static final int NULL_CHECKS = 2;

    private final Store store;

    public ExpressCheckout(Store store) {
        this.store = store;
    }

    public Closed rebuy(OrderData o) {
        Customer c = store.findCustomer(o.customerId());   // recompra exige login
        Carrier carrier = store.carrierFor(o.region());
        if (carrier == null) {
            throw new IllegalStateException("ainda não entregamos em " + o.region());
        }
        Coupon coupon = store.findCoupon(o.couponCode());
        long discount = coupon != null ? coupon.discountCents(o.subtotalCents()) : 0;
        long total = o.subtotalCents() - discount + carrier.rateCents();
        long points = c.loyalty().pointsFor(total);   // 💥 nem todo cliente participa do programa
        c.loyalty().credit(points);
        return new Closed(o.id(), o.subtotalCents(), discount, carrier.rateCents(), total, points,
                Receipt.text(c, coupon, points, total));
    }
}
