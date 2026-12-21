package designpatterns.principles.lsp.before;

import designpatterns.principles.lsp.Freight;
import designpatterns.principles.lsp.Receipt;

import java.util.ArrayList;
import java.util.List;

/** O carrinho escrito contra o contrato de Product, confiando que qualquer subtipo o cumpre. */
public final class Cart {

    public record Line(Product product, int qty) { }

    private final List<Line> lines = new ArrayList<>();

    public Cart add(Product p, int qty) {
        lines.add(new Line(p, qty));
        return this;
    }

    public Receipt checkout(int couponPercent) {
        int grams = 0;
        long subtotal = 0;
        long discounted = 0;
        for (Line l : lines) {
            grams += l.product().weightGrams() * l.qty();
            subtotal += l.product().priceCents() * l.qty();
            long unit = couponPercent > 0 ? l.product().applyDiscount(couponPercent) : l.product().priceCents();
            discounted += unit * l.qty();
        }
        for (Line l : lines) {
            if (!l.product().reserveStock(l.qty())) {
                throw new IllegalStateException("sem estoque: " + l.product().name());
            }
        }
        long freight = Freight.cents(grams);
        return new Receipt(subtotal, subtotal - discounted, freight, discounted + freight);
    }
}
