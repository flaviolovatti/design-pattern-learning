package designpatterns.architecture.domainevents.after;

import designpatterns.architecture.domainevents.Store;

/** Onde os handlers são registrados. Regra nova = uma linha aqui e uma classe nova. */
public final class Wiring {

    private Wiring() {
    }

    public static PayOrder payOrder(Store s, boolean withCoupon) {
        EventDispatcher d = new EventDispatcher()
                .on(OrderPaid.class, new SendConfirmationEmail(s.mailer))
                .on(OrderPaid.class, new CreditLoyaltyPoints(s.loyalty))
                .on(OrderPaid.class, new StartPicking(s.warehouse))
                .on(OrderPaid.class, new IssueInvoice(s.invoices));
        if (withCoupon) {
            d.on(OrderPaid.class, new IssueRepurchaseCoupon(s.coupons));
        }
        return new PayOrder(s.db, new OrderRepository(s.db), d);
    }
}
