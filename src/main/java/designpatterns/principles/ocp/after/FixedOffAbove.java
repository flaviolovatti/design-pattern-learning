package designpatterns.principles.ocp.after;

import static designpatterns.principles.ocp.Money.reais;
import static designpatterns.common.Console.brl;

/** Valor fixo de desconto quando o pedido, já com os descontos de item, passa do mínimo. */
public record FixedOffAbove(long minCents, long offCents) implements DiscountRule {

    @Override
    public Stage stage() {
        return Stage.ORDER;
    }

    @Override
    public Adjustment apply(Context ctx) {
        return ctx.running() < minCents ? Adjustment.NONE
                : new Adjustment(offCents, 0, "R$ " + reais(offCents) + " acima de R$ " + reais(minCents) + ": -" + brl(offCents));
    }

    @Override
    public String banner() {
        return "R$ " + reais(offCents) + " off acima de R$ " + reais(minCents);
    }
}
