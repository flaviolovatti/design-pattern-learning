package designpatterns.principles.ocp.after;

import static designpatterns.common.Console.brl;
import designpatterns.principles.ocp.Cart.Item;

/** Leve 3, pague 2: a cada três unidades do mesmo item da categoria, uma sai de graça. */
public record BuyThreePayTwo(String category) implements DiscountRule {

    @Override
    public Stage stage() {
        return Stage.ITEM;
    }

    @Override
    public Adjustment apply(Context ctx) {
        long off = 0;
        for (Item i : ctx.cart().items()) {
            if (i.category().equals(category)) {
                off += (i.qty() / 3) * i.unitCents();
            }
        }
        return off == 0 ? Adjustment.NONE : new Adjustment(off, 0, "leve 3 pague 2 em " + category + ": -" + brl(off));
    }

    @Override
    public String banner() {
        return "Leve 3, pague 2 em " + category;
    }
}
