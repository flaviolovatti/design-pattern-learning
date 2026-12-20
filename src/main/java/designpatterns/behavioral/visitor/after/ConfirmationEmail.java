package designpatterns.behavioral.visitor.after;

import static designpatterns.common.Console.brl;

import designpatterns.behavioral.visitor.after.Items.Digital;
import designpatterns.behavioral.visitor.after.Items.GiftCard;
import designpatterns.behavioral.visitor.after.Items.Item;
import designpatterns.behavioral.visitor.after.Items.Physical;
import designpatterns.behavioral.visitor.after.Items.Service;
import designpatterns.behavioral.visitor.after.Items.Subscription;

import java.util.List;

/** Uma linha por item no e-mail de confirmação. */
public final class ConfirmationEmail implements ItemVisitor<String> {

    @Override
    public String visitPhysical(Physical item) {
        return item.name() + ": chega em até 5 dias úteis";
    }

    @Override
    public String visitDigital(Digital item) {
        return item.name() + ": link de acesso enviado para o seu e-mail";
    }

    @Override
    public String visitService(Service item) {
        return item.name() + ": o técnico vai ligar para agendar (" + item.hours() + " h)";
    }

    @Override
    public String visitGiftCard(GiftCard item) {
        return "Vale-presente de " + brl(item.priceCents()) + ": código enviado ao presenteado";
    }

    @Override
    public String visitSubscription(Subscription item) {
        return item.name() + ": 1ª caixa em até 5 dias úteis, renova todo mês (" + item.months() + " meses)";
    }

    public static List<String> lines(List<Item> items) {
        ConfirmationEmail email = new ConfirmationEmail();
        return items.stream().map(i -> i.accept(email)).toList();
    }
}
