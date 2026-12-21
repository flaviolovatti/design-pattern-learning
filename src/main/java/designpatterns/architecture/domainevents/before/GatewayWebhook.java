package designpatterns.architecture.domainevents.before;

import designpatterns.architecture.domainevents.Sample;
import designpatterns.architecture.domainevents.Store;

/** O gateway avisa que o boleto compensou. Quem escreveu pensou na logística, não no cliente. */
public final class GatewayWebhook {

    private final Store s;

    public GatewayWebhook(Store s) {
        this.s = s;
    }

    public String onPaid(String orderId) {
        Sample.OrderData o = Sample.order(orderId);
        s.db.begin();
        s.db.update(orderId, "PAGO");
        s.warehouse.pick(orderId);
        s.invoices.issue(orderId, o.totalCents());
        s.db.commit();
        // e-mail e pontos: ficaram de fora
        return "pago";
    }
}
