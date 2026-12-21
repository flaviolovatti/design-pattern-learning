package designpatterns.principles.ocp.after;

import static designpatterns.common.Console.brl;
import static designpatterns.principles.ocp.Money.reais;

/**
 * A campanha da Black Friday, inteira num arquivo novo: 5% acima de R$ 500 e 10% acima de R$ 1.000.
 * Nenhuma linha das outras regras nem do motor mudou para ela existir.
 */
public record ProgressiveTiers(long tier1Cents, int pct1, long tier2Cents, int pct2) implements DiscountRule {

    public static ProgressiveTiers blackFriday() {
        return new ProgressiveTiers(50_000, 5, 100_000, 10);
    }

    @Override
    public Stage stage() {
        return Stage.ORDER;
    }

    @Override
    public Adjustment apply(Context ctx) {
        long pct = ctx.running() >= tier2Cents ? pct2 : ctx.running() >= tier1Cents ? pct1 : 0;
        long off = ctx.running() * pct / 100;
        return off == 0 ? Adjustment.NONE : new Adjustment(off, 0, "progressivo " + pct + "%: -" + brl(off));
    }

    @Override
    public String banner() {
        return "Black Friday: " + pct1 + "% acima de R$ " + reais(tier1Cents) + ", " + pct2 + "% acima de R$ " + reais(tier2Cents);
    }
}
