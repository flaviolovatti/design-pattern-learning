package designpatterns.behavioral.visitor.before;

import static designpatterns.common.Console.brl;

import designpatterns.behavioral.visitor.before.Items.Digital;
import designpatterns.behavioral.visitor.before.Items.GiftCard;
import designpatterns.behavioral.visitor.before.Items.Item;
import designpatterns.behavioral.visitor.before.Items.Physical;
import designpatterns.behavioral.visitor.before.Items.Service;

import java.util.ArrayList;
import java.util.List;

/** Uma linha por item no e-mail de confirmação do pedido. */
public final class ConfirmationEmail {

    public List<String> lines(List<Item> items) {
        List<String> lines = new ArrayList<>();
        for (Item item : items) {
            if (item instanceof Physical p) {
                lines.add(p.name() + ": chega em até 5 dias úteis");
            } else if (item instanceof Digital d) {
                lines.add(d.name() + ": link de acesso enviado para o seu e-mail");
            } else if (item instanceof Service s) {
                lines.add(s.name() + ": o técnico vai ligar para agendar (" + s.hours() + " h)");
            } else if (item instanceof GiftCard g) {
                lines.add("Vale-presente de " + brl(g.priceCents()) + ": código enviado ao presenteado");
            }
            // sem else: um tipo que ninguém previu simplesmente não aparece no e-mail
        }
        return lines;
    }
}
