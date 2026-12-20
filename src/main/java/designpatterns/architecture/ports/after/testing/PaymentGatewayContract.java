package designpatterns.architecture.ports.after.testing;

import static designpatterns.common.Console.brl;

import designpatterns.architecture.ports.after.core.PaymentGateway;
import designpatterns.architecture.ports.after.core.PaymentGateway.Status;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * O contrato da porta PaymentGateway: o que todo adaptador tem que cumprir para que o núcleo
 * possa confiar nele. Roda contra o fake, o PagaFácil e o PixNow, com o mesmo código.
 */
public final class PaymentGatewayContract {

    /** O adaptador, um jeito de derrubar o provedor e um jeito de ver quanto ele cobrou de fato. */
    public record Subject(String name, PaymentGateway gateway, Consumer<Boolean> setOnline, LongSupplier lastCharged) {
    }

    public record Check(String name, boolean passed, String detail) {
    }

    public static List<Check> run(Subject s) {
        List<Check> out = new ArrayList<>();
        s.setOnline().accept(true);

        PaymentGateway.Charge ok = s.gateway().charge("tok_ok", 24980);
        long charged = s.lastCharged().getAsLong();
        out.add(new Check("aprova e cobra o valor exato", ok.status() == Status.APPROVED && charged == 24980,
                "cobrou " + brl(charged) + " de " + brl(24980)));

        PaymentGateway.Charge no = s.gateway().charge("tok_recusado", 24980);
        out.add(new Check("recusa o cartão recusado", no.status() == Status.DECLINED, "veio " + no.status()));

        s.setOnline().accept(false);
        String detail;
        boolean passed;
        try {
            PaymentGateway.Charge down = s.gateway().charge("tok_ok", 24980);
            passed = down.status() == Status.UNAVAILABLE;
            detail = "veio " + down.status();
        } catch (RuntimeException e) {
            passed = false;
            detail = "lançou " + e.getClass().getSimpleName();
        }
        out.add(new Check("fora do ar vira UNAVAILABLE, sem exceção", passed, detail));
        s.setOnline().accept(true);
        return out;
    }
}
