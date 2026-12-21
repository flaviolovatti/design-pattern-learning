package designpatterns.principles.ocp.modern;

import static designpatterns.principles.ocp.Money.reais;
import static designpatterns.common.Console.brl;
import designpatterns.principles.ocp.Cart;
import designpatterns.principles.ocp.Cart.Item;
import designpatterns.principles.ocp.Quote;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Moderno: as campanhas como records de uma hierarquia selada, e cada operação como uma função
 * com switch exaustivo. A hierarquia fica fechada de propósito: operação nova é uma função nova;
 * tipo novo obriga a mexer em todos os switches, e o compilador aponta cada um.
 */
public final class Promotions {

    private Promotions() {
    }

    public sealed interface Campaign permits CategoryPercent, BuyThreePayTwo, Progressive, FixedOffAbove, FreeShippingAbove { }

    public record CategoryPercent(String category, int pct) implements Campaign { }

    public record BuyThreePayTwo(String category) implements Campaign { }

    public record Progressive(long tier1Cents, int pct1, long tier2Cents, int pct2) implements Campaign { }

    public record FixedOffAbove(long minCents, long offCents) implements Campaign { }

    public record FreeShippingAbove(long minCents) implements Campaign { }

    public static List<Campaign> regular() {
        return List.of(new CategoryPercent("ELETRONICOS", 10), new BuyThreePayTwo("MODA"),
                new FixedOffAbove(40_000, 3_000), new FreeShippingAbove(29_900));
    }

    public static List<Campaign> blackFriday() {
        return List.of(new CategoryPercent("ELETRONICOS", 10), new BuyThreePayTwo("MODA"),
                new Progressive(50_000, 5, 100_000, 10), new FixedOffAbove(40_000, 3_000), new FreeShippingAbove(29_900));
    }

    // ---------- operação 1: em que estágio a campanha entra ----------
    static int stage(Campaign c) {
        return switch (c) {
            case CategoryPercent p -> 0;
            case BuyThreePayTwo b -> 0;
            case Progressive p -> 1;
            case FixedOffAbove f -> 1;
            case FreeShippingAbove f -> 2;
        };
    }

    // ---------- operação 2: quanto tira do pedido (o frete é tratado à parte) ----------
    static long orderOff(Campaign c, Cart cart, long running) {
        return switch (c) {
            case CategoryPercent(var cat, var pct) ->
                    cart.items().stream().filter(i -> i.category().equals(cat)).mapToLong(Item::lineCents).sum() * pct / 100;
            case BuyThreePayTwo(var cat) ->
                    cart.items().stream().filter(i -> i.category().equals(cat)).mapToLong(i -> (i.qty() / 3) * i.unitCents()).sum();
            case Progressive(var t1, var p1, var t2, var p2) -> running * (running >= t2 ? p2 : running >= t1 ? p1 : 0) / 100;
            case FixedOffAbove(var min, var off) -> running >= min ? off : 0;
            case FreeShippingAbove f -> 0;
        };
    }

    public static Quote quote(Cart cart, List<Campaign> campaigns) {
        long running = cart.subtotal();
        long shipping = cart.shippingCents();
        List<String> lines = new ArrayList<>();
        List<Campaign> ordered = campaigns.stream().sorted(Comparator.comparingInt(Promotions::stage)).toList();
        for (Campaign c : ordered) {
            if (c instanceof FreeShippingAbove(var min)) {
                if (running >= min && shipping > 0) {
                    lines.add("frete grátis: -" + brl(shipping));
                    shipping = 0;
                }
                continue;
            }
            long off = orderOff(c, cart, running);
            if (off > 0) {
                running -= off;
                lines.add(reportLabel(c) + ": -" + brl(off));
            }
        }
        long subtotal = cart.subtotal();
        return new Quote(cart.id(), subtotal, subtotal - running, shipping, running + shipping, lines);
    }

    // ---------- operação 3: o banner da home ----------
    public static String banner(Campaign c) {
        return switch (c) {
            case CategoryPercent(var cat, var pct) -> pct + "% off em " + cat;
            case BuyThreePayTwo(var cat) -> "Leve 3, pague 2 em " + cat;
            case Progressive(var t1, var p1, var t2, var p2) ->
                    "Black Friday: " + p1 + "% acima de R$ " + reais(t1) + ", " + p2 + "% acima de R$ " + reais(t2);
            case FixedOffAbove(var min, var off) -> "R$ " + reais(off) + " off acima de R$ " + reais(min);
            case FreeShippingAbove(var min) -> "Frete grátis acima de R$ " + reais(min);
        };
    }

    // ---------- operação 4: o rótulo do relatório ----------
    public static String reportLabel(Campaign c) {
        return switch (c) {
            case CategoryPercent p -> "percentual";
            case BuyThreePayTwo b -> "leve 3 pague 2";
            case Progressive p -> "progressivo";
            case FixedOffAbove f -> "valor fixo";
            case FreeShippingAbove f -> "frete";
        };
    }

    // ---------- operação 5, pedida depois: o texto legal do e-mail. Nenhum record mudou. ----------
    public static String legalText(Campaign c) {
        return switch (c) {
            case CategoryPercent(var cat, var pct) -> "Desconto de " + pct + "% válido para produtos da categoria " + cat + ".";
            case BuyThreePayTwo(var cat) -> "A cada 3 unidades do mesmo produto de " + cat + ", a de menor valor sai grátis.";
            case Progressive(var t1, var p1, var t2, var p2) ->
                    "Desconto calculado sobre o subtotal com os demais descontos de item já aplicados.";
            case FixedOffAbove(var min, var off) -> "Não cumulativo com cupons. Pedido mínimo de R$ " + reais(min) + ".";
            case FreeShippingAbove(var min) -> "Frete grátis para entregas padrão, pedidos a partir de R$ " + reais(min) + ".";
        };
    }
}
