package designpatterns.principles.ocp.after;

import static designpatterns.common.Console.brl;
import designpatterns.principles.ocp.Cart.Item;

/** Percentual sobre os itens de uma categoria. */
public record CategoryPercent(String category, int pct) implements DiscountRule {

    @Override
    public Stage stage() {
        return Stage.ITEM;
    }

    @Override
    public Adjustment apply(Context ctx) {
        long base = ctx.cart().items().stream().filter(i -> i.category().equals(category)).mapToLong(Item::lineCents).sum();
        long off = base * pct / 100;
        return off == 0 ? Adjustment.NONE : new Adjustment(off, 0, pct + "% em " + category + ": -" + brl(off));
    }

    @Override
    public String banner() {
        return pct + "% off em " + category;
    }
}
