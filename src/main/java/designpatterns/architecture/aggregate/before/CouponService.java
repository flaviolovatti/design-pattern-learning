package designpatterns.architecture.aggregate.before;

import designpatterns.architecture.aggregate.Coupon;

/** A regra do pedido mínimo existe, mas só aqui: ela é conferida quando o cupom entra, e nunca mais. */
public class CouponService {

    public boolean apply(Order order, Coupon coupon) {
        long subtotal = 0;
        for (OrderItem i : order.items) {
            subtotal += i.quantity * i.product.priceCents;
        }
        if (subtotal < coupon.minCents()) {
            return false;
        }
        order.coupon = coupon;
        order.discountCents = coupon.offCents();
        order.totalCents -= coupon.offCents();
        return true;
    }
}
