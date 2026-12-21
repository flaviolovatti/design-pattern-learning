package designpatterns.architecture.domainevents.before;

import designpatterns.architecture.domainevents.Sample;
import designpatterns.architecture.domainevents.Store;

/**
 * Pagamento pelo app: marca o pedido como pago e chama, um a um, todos os interessados,
 * dentro da mesma transação. Conhece cinco sistemas, e cada regra nova é uma linha a mais aqui.
 */
public final class PaymentService {

    private final Store s;

    public PaymentService(Store s) {
        this.s = s;
    }

    public String pay(String orderId) {
        Sample.OrderData o = Sample.order(orderId);
        s.db.begin();
        try {
            s.db.update(orderId, "PAGO");
            s.loyalty.credit(orderId, o.totalCents() / 100);
            s.warehouse.pick(orderId);
            s.mailer.send(orderId, o.customer(), "Pedido " + orderId + " pago!");
            s.invoices.issue(orderId, o.totalCents());
            s.db.commit();
            return "pago";
        } catch (RuntimeException e) {
            s.db.rollback();
            return "falhou: " + e.getMessage();
        }
    }
}
