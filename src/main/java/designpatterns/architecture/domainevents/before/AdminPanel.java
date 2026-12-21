package designpatterns.architecture.domainevents.before;

import designpatterns.architecture.domainevents.Sample;
import designpatterns.architecture.domainevents.Store;

/** O atendimento marca como pago um pedido pago por PIX fora do app. Copiou só o que lembrou. */
public final class AdminPanel {

    private final Store s;

    public AdminPanel(Store s) {
        this.s = s;
    }

    public String markPaid(String orderId) {
        Sample.OrderData o = Sample.order(orderId);
        s.db.begin();
        s.db.update(orderId, "PAGO");
        s.mailer.send(orderId, o.customer(), "Pedido " + orderId + " pago!");
        s.db.commit();
        // pontos, separação e nota: ninguém lembrou
        return "pago";
    }
}
