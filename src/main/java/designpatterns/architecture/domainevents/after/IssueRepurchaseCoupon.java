package designpatterns.architecture.domainevents.after;

import designpatterns.architecture.domainevents.Store;

/** A regra nova do marketing: compras a partir de R$ 300,00 ganham cupom de recompra. Nenhuma outra classe mudou. */
public final class IssueRepurchaseCoupon implements EventHandler<OrderPaid> {

    private final Store.Coupons coupons;

    public IssueRepurchaseCoupon(Store.Coupons coupons) {
        this.coupons = coupons;
    }

    @Override
    public void handle(OrderPaid e) {
        if (e.totalCents() >= 30_000) {
            coupons.issue(e.orderId());
        }
    }
}
