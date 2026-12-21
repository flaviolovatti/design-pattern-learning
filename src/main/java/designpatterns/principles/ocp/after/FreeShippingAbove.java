package designpatterns.principles.ocp.after;

import static designpatterns.principles.ocp.Money.reais;
import static designpatterns.common.Console.brl;

/** Frete grátis quando o pedido, já com todos os descontos, passa do mínimo. */
public record FreeShippingAbove(long minCents) implements DiscountRule {

    @Override
    public Stage stage() {
        return Stage.SHIPPING;
    }

    @Override
    public Adjustment apply(Context ctx) {
        return ctx.running() < minCents || ctx.shipping() == 0 ? Adjustment.NONE
                : new Adjustment(0, ctx.shipping(), "frete grátis: -" + brl(ctx.shipping()));
    }

    @Override
    public String banner() {
        return "Frete grátis acima de R$ " + reais(minCents);
    }
}
