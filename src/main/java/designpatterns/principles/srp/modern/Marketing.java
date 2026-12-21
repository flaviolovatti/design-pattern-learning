package designpatterns.principles.srp.modern;

import static designpatterns.common.Console.brl;

import designpatterns.principles.srp.modern.Orders.Order;

/** O módulo do marketing: o e-mail como dado, montado numa função coesa (assunto, valores e texto mudam juntos). */
public final class Marketing {

    private Marketing() {
    }

    public record Email(String to, String subject, String body) { }

    public static Email email(Order o) {
        return new Email(o.email(), "Seu pedido " + o.id(),
                "Você pagou " + brl(o.charged()) + " e economizou " + brl(o.coupon()) + " com o cupom.");
    }
}
