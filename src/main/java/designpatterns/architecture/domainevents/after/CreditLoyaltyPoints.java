package designpatterns.architecture.domainevents.after;

import designpatterns.architecture.domainevents.Store;

/** Fidelidade: 1 ponto por real pago. */
public final class CreditLoyaltyPoints implements EventHandler<OrderPaid> {

    private final Store.Loyalty loyalty;

    public CreditLoyaltyPoints(Store.Loyalty loyalty) {
        this.loyalty = loyalty;
    }

    @Override
    public void handle(OrderPaid e) {
        loyalty.credit(e.orderId(), e.totalCents() / 100);
    }
}
