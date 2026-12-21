package designpatterns.principles.lsp.after;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Um teste de contrato por capacidade, rodado contra todo tipo que a declara.
 * O tipo que não declara a capacidade não é testado nela: "—" na tabela, não ✗.
 */
public final class CapabilityContract {

    private CapabilityContract() {
    }

    /** ✓, ✗ ou — (não declara) para Shippable, Discountable e Reservable. */
    public record Row(String type, String shippable, String discountable, String reservable) { }

    public static Row run(Supplier<? extends Sellable> fresh) {
        Sellable probe = fresh.get();
        String type = probe.getClass().getSimpleName();
        String ship = probe instanceof Shippable ? mark(() -> ((Shippable) fresh.get()).weightGrams() > 0) : "—";
        String disc = probe instanceof Discountable ? mark(() -> {
            Discountable d = (Discountable) fresh.get();
            return d.discountedCents(10) == d.priceCents() * 90 / 100 && d.discountedCents(0) == d.priceCents();
        }) : "—";
        String res = probe instanceof Reservable ? mark(() -> {
            Reservable r = (Reservable) fresh.get();
            int before = r.available();
            boolean two = r.reserve(2) && r.available() == before - 2;
            Reservable r2 = (Reservable) fresh.get();
            int b2 = r2.available();
            boolean above = !r2.reserve(b2 + 1) && r2.available() == b2;
            return two && above;
        }) : "—";
        return new Row(type, ship, disc, res);
    }

    public static List<Row> runAll(List<Supplier<? extends Sellable>> types) {
        List<Row> out = new ArrayList<>();
        types.forEach(t -> out.add(run(t)));
        return out;
    }

    private interface Body {
        boolean run();
    }

    private static String mark(Body b) {
        try {
            return b.run() ? "✓" : "✗";
        } catch (RuntimeException e) {
            return "✗ " + e.getClass().getSimpleName();
        }
    }
}
