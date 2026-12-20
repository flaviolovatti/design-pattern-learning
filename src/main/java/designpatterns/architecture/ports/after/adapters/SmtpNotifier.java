package designpatterns.architecture.ports.after.adapters;

import static designpatterns.common.Console.brl;

import designpatterns.architecture.ports.MailServer;
import designpatterns.architecture.ports.after.core.Notifier;

/** Adaptador de saída: a porta Notifier vira um e-mail de verdade. */
public final class SmtpNotifier implements Notifier {

    private final MailServer mail;

    public SmtpNotifier(MailServer mail) {
        this.mail = mail;
    }

    @Override
    public void orderConfirmed(String email, String orderId, long totalCents) {
        mail.send(email, "Pedido " + orderId + " confirmado: " + brl(totalCents));
    }
}
