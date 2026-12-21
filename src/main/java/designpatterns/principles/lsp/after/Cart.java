package designpatterns.principles.lsp.after;

import designpatterns.principles.lsp.Freight;
import designpatterns.principles.lsp.Receipt;

import java.util.ArrayList;
import java.util.List;

/**
 * O carrinho pergunta pela capacidade (Shippable, Discountable, Reservable), nunca pela classe concreta.
 * Um tipo novo entra sem mudar uma linha daqui, desde que cumpra o contrato do que declara.
 */
public final class Cart {

    public record Line(Sellable item, int qty) { }

    /** Lançada quando um item Reservable recusa a reserva; faz parte do contrato do checkout. */
    public static final class SoldOutException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public SoldOutException(String name) {
            super("esgotado: " + name);
        }
    }

    private final List<Line> lines = new ArrayList<>();

    public Cart add(Sellable item, int qty) {
        lines.add(new Line(item, qty));
        return this;
    }

    public Receipt checkout(int couponPercent) {
        int grams = 0;
        long subtotal = 0;
        long discounted = 0;
        for (Line l : lines) {
            Sellable s = l.item();
            subtotal += s.priceCents() * l.qty();
            if (s instanceof Shippable sh) {
                grams += sh.weightGrams() * l.qty();
            }
            long unit = couponPercent > 0 && s instanceof Discountable d ? d.discountedCents(couponPercent) : s.priceCents();
            discounted += unit * l.qty();
        }
        for (Line l : lines) {
            if (l.item() instanceof Reservable r && !r.reserve(l.qty())) {
                throw new SoldOutException(r.name());
            }
        }
        long freight = Freight.cents(grams);
        return new Receipt(subtotal, subtotal - discounted, freight, discounted + freight);
    }
}
