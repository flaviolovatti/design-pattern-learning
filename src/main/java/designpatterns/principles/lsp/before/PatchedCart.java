package designpatterns.principles.lsp.before;

import designpatterns.principles.lsp.Freight;
import designpatterns.principles.lsp.Receipt;
import designpatterns.principles.lsp.before.Cart.Line;

import java.util.ArrayList;
import java.util.List;

/**
 * O conserto de sempre: o carrinho passa a perguntar a classe concreta.
 * São 3 instanceof aqui, e cada subtipo novo vai pedir mais um.
 */
public final class PatchedCart {

    private final List<Line> lines = new ArrayList<>();

    public PatchedCart add(Product p, int qty) {
        lines.add(new Line(p, qty));
        return this;
    }

    public List<Line> lines() {
        return List.copyOf(lines);
    }

    public Receipt checkout(int couponPercent) {
        int grams = 0;
        long subtotal = 0;
        long discounted = 0;
        for (Line l : lines) {
            Product p = l.product();
            if (!(p instanceof DigitalProduct)) {                         // instanceof 1
                grams += p.weightGrams() * l.qty();
            }
            subtotal += p.priceCents() * l.qty();
            long unit = couponPercent > 0 && !(p instanceof GiftCard)     // instanceof 2
                    ? p.applyDiscount(couponPercent) : p.priceCents();
            discounted += unit * l.qty();
        }
        for (Line l : lines) {
            Product p = l.product();
            boolean ok = true;
            if (p instanceof PreorderProduct) {                           // instanceof 3
                for (int i = 0; i < l.qty(); i++) {
                    ok &= p.reserveStock(1);
                }
            } else {
                ok = p.reserveStock(l.qty());
            }
            if (!ok) {
                throw new IllegalStateException("sem estoque: " + p.name());
            }
        }
        long freight = Freight.cents(grams);
        return new Receipt(subtotal, subtotal - discounted, freight, discounted + freight);
    }
}
