package designpatterns.principles.ocp.before;

import static designpatterns.principles.ocp.Money.reais;
import static designpatterns.common.Console.brl;
import designpatterns.principles.ocp.Cart;
import designpatterns.principles.ocp.Cart.Item;
import designpatterns.principles.ocp.Quote;

import java.util.ArrayList;
import java.util.List;

/**
 * O método central dos descontos: um switch sobre o tipo, que cresce a cada campanha nova.
 * A Black Friday entrou aqui, entre o FIXED e o FREE_SHIPPING, e esqueceu o break.
 */
public final class DiscountCalculator {

    @SuppressWarnings("fallthrough")   // o javac avisava (-Xlint:fallthrough); alguém silenciou o aviso junto com o case novo
    public Quote quote(Cart cart, List<Campaign> campaigns) {
        long running = cart.subtotal();
        long shipping = cart.shippingCents();
        List<String> lines = new ArrayList<>();
        for (Campaign c : campaigns) {
            switch (c.type) {
                case "PERCENT": {
                    long base = cart.items().stream().filter(i -> i.category().equals(c.category)).mapToLong(Item::lineCents).sum();
                    long off = base * c.pct / 100;
                    if (off > 0) {
                        running -= off;
                        lines.add(c.pct + "% em " + c.category + ": -" + brl(off));
                    }
                    break;
                }
                case "BUY3PAY2": {
                    long off = 0;
                    for (Item i : cart.items()) {
                        if (i.category().equals(c.category)) {
                            off += (i.qty() / 3) * i.unitCents();
                        }
                    }
                    if (off > 0) {
                        running -= off;
                        lines.add("leve 3 pague 2 em " + c.category + ": -" + brl(off));
                    }
                    break;
                }
                case "FIXED":
                    if (running >= c.minCents) {
                        running -= c.offCents;
                        lines.add("R$ " + reais(c.offCents) + " acima de R$ " + reais(c.minCents) + ": -" + brl(c.offCents));
                    }
                    break;
                case "PROGRESSIVE": {   // Black Friday: entrou no meio do switch
                    long pct = running >= 100_000 ? 10 : running >= 50_000 ? 5 : 0;
                    long off = running * pct / 100;
                    if (off > 0) {
                        running -= off;
                        lines.add("progressivo " + pct + "%: -" + brl(off));
                    }
                }   // faltou o break: cai no FREE_SHIPPING com minCents = 0
                case "FREE_SHIPPING":
                    if (running >= c.minCents && shipping > 0) {
                        lines.add("frete grátis: -" + brl(shipping));
                        shipping = 0;
                    }
                    break;
                default:
                    throw new IllegalArgumentException("tipo de campanha desconhecido: " + c.type);
            }
        }
        long subtotal = cart.subtotal();
        return new Quote(cart.id(), subtotal, subtotal - running, shipping, running + shipping, lines);
    }
}
