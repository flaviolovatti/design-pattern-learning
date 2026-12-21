package designpatterns.principles.lsp.before;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * O teste de contrato de Product: as mesmas verificações contra cada subtipo.
 * Se um subtipo falha, quem usa Product não pode recebê-lo sem saber qual é.
 */
public final class ProductContract {

    private ProductContract() {
    }

    public record Check(String name, boolean ok, String note) { }

    public static final List<String> NAMES = List.of(
            "weightGrams() > 0, sem exceção",
            "applyDiscount(10) = 90% do preço",
            "reserveStock(2) é aceito",
            "reserveStock(1) baixa o estoque em 1",
            "reserveStock(2) baixa o estoque em 2",
            "reserva acima do estoque devolve false");

    public static List<Check> run(Supplier<Product> fresh) {
        List<Check> out = new ArrayList<>();
        out.add(check(NAMES.get(0), () -> fresh.get().weightGrams() > 0));
        out.add(check(NAMES.get(1), () -> {
            Product p = fresh.get();
            return p.applyDiscount(10) == p.priceCents() * 90 / 100;
        }));
        out.add(check(NAMES.get(2), () -> {
            fresh.get().reserveStock(2);
            return true;
        }));
        out.add(check(NAMES.get(3), () -> {
            Product p = fresh.get();
            int before = p.stock();
            return p.reserveStock(1) && p.stock() == before - 1;
        }));
        out.add(check(NAMES.get(4), () -> {
            Product p = fresh.get();
            int before = p.stock();
            return p.reserveStock(2) && p.stock() == before - 2;
        }));
        out.add(check(NAMES.get(5), () -> {
            Product p = fresh.get();
            int before = p.stock();
            return !p.reserveStock(before + 1) && p.stock() == before;
        }));
        return out;
    }

    private interface Body {
        boolean run();
    }

    private static Check check(String name, Body body) {
        try {
            boolean ok = body.run();
            return new Check(name, ok, ok ? "" : "devolveu true e o estoque não mudou");
        } catch (RuntimeException e) {
            return new Check(name, false, e.getClass().getSimpleName());
        }
    }
}
