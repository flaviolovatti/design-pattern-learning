package designpatterns.principles.lsp.modern;

import designpatterns.principles.lsp.Freight;
import designpatterns.principles.lsp.Receipt;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Moderno: a variação entre itens vira dado. Um sealed interface com quatro records, e cada regra
 * (peso, preço com cupom, reserva) é um switch exaustivo. Não há subtipo que prometa o que não cumpre,
 * porque não há método herdado para sobrescrever; e um quinto record faz os três switch pararem de compilar.
 */
public final class Items {

    private Items() {
    }

    public sealed interface Item permits Physical, Digital, GiftCard, Preorder {
        String sku();

        String name();

        long priceCents();
    }

    public record Physical(String sku, String name, long priceCents, int weightGrams) implements Item { }

    public record Digital(String sku, String name, long priceCents) implements Item { }

    public record GiftCard(String sku, String name, long priceCents, int weightGrams) implements Item { }

    public record Preorder(String sku, String name, long priceCents, int weightGrams) implements Item { }

    public record Line(Item item, int qty) {
        public Line {
            if (qty < 1) {
                throw new IllegalArgumentException("quantidade inválida: " + qty);
            }
        }
    }

    /** Peso no frete: o e-book pesa zero porque o switch diz, não porque alguém lembrou de um if. */
    public static int grams(Item item) {
        return switch (item) {
            case Physical p -> p.weightGrams();
            case GiftCard g -> g.weightGrams();
            case Preorder p -> p.weightGrams();
            case Digital d -> 0;
        };
    }

    /** Preço unitário com cupom: o vale-presente não tem desconto, e isso está escrito num lugar só. */
    public static long unitPrice(Item item, int couponPercent) {
        return switch (item) {
            case GiftCard g -> g.priceCents();
            case Physical p -> off(p.priceCents(), couponPercent);
            case Digital d -> off(d.priceCents(), couponPercent);
            case Preorder p -> off(p.priceCents(), couponPercent);
        };
    }

    /** Se o item consome estoque. O e-book não consome; os outros três, sim (o lote da pré-venda também). */
    public static boolean counted(Item item) {
        return switch (item) {
            case Digital d -> false;
            case Physical p -> true;
            case GiftCard g -> true;
            case Preorder p -> true;
        };
    }

    private static long off(long price, int percent) {
        return price * (100 - percent) / 100;
    }

    /** Estoque por sku. A reserva é tudo ou nada: confere todas as linhas antes de baixar alguma. */
    public static final class Inventory {
        private final Map<String, Integer> left = new HashMap<>();

        public Inventory put(String sku, int qty) {
            left.put(sku, qty);
            return this;
        }

        public int left(String sku) {
            return left.getOrDefault(sku, 0);
        }
    }

    public sealed interface Outcome {
        record Paid(Receipt receipt) implements Outcome { }

        record SoldOut(String name, int wanted, int left) implements Outcome { }
    }

    public static Outcome checkout(List<Line> lines, int couponPercent, Inventory stock) {
        for (Line l : lines) {
            if (counted(l.item()) && stock.left(l.item().sku()) < l.qty()) {
                return new Outcome.SoldOut(l.item().name(), l.qty(), stock.left(l.item().sku()));
            }
        }
        int grams = 0;
        long subtotal = 0;
        long discounted = 0;
        for (Line l : lines) {
            grams += grams(l.item()) * l.qty();
            subtotal += l.item().priceCents() * l.qty();
            discounted += (couponPercent > 0 ? unitPrice(l.item(), couponPercent) : l.item().priceCents()) * l.qty();
            if (counted(l.item())) {
                stock.left.merge(l.item().sku(), -l.qty(), Integer::sum);
            }
        }
        long freight = Freight.cents(grams);
        return new Outcome.Paid(new Receipt(subtotal, subtotal - discounted, freight, discounted + freight));
    }
}
