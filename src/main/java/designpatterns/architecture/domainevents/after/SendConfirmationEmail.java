package designpatterns.architecture.domainevents.after;

import designpatterns.architecture.domainevents.Store;

/** E-mail de confirmação: reage a OrderPaid. */
public final class SendConfirmationEmail implements EventHandler<OrderPaid> {

    private final Store.Mailer mailer;

    public SendConfirmationEmail(Store.Mailer mailer) {
        this.mailer = mailer;
    }

    @Override
    public void handle(OrderPaid e) {
        mailer.send(e.orderId(), e.customer(), "Pedido " + e.orderId() + " pago!");
    }
}
