package designpatterns.behavioral.mediator;

import static designpatterns.common.Console.brl;

import java.util.List;

/**
 * As regras de preço do checkout, compartilhadas pelas três versões. Não são o assunto do exemplo:
 * o assunto é quem avisa quem quando algo muda na tela. Elas ficam aqui, fora do mediador, de propósito
 * (veja o cenário 3: o mediador coordena, não calcula).
 */
public final class Pricing {

    private Pricing() {
    }

    public enum Payment { PIX, CARTAO }

    public record ShippingOption(String id, long cents, int days) {
        @Override public String toString() { return id + " " + brl(cents) + " (" + days + " dias)"; }
    }

    /**
     * @param subtotal        os produtos
     * @param productDiscount cupom DEZ: 10% nos produtos
     * @param shipping        o frete escolhido, já com o cupom FRETEGRATIS aplicado
     * @param giftCard        vale-presente usado (no máximo o que falta pagar)
     * @param pixDiscount     5% no Pix, sobre o que sobra
     * @param total           o que o cliente paga
     */
    public record Totals(long subtotal, long productDiscount, long shipping, long giftCard, long pixDiscount, long total) {
    }

    public static boolean validCep(String cep) {
        return cep != null && cep.matches("\\d{5}-\\d{3}");
    }

    /** CEPs começando com 0 são da capital de São Paulo, perto do CD; o resto é longe. */
    public static List<ShippingOption> quote(String cep) {
        if (!validCep(cep)) return List.of();
        return cep.startsWith("0")
                ? List.of(new ShippingOption("PAC", 1_990, 5), new ShippingOption("SEDEX", 3_490, 2))
                : List.of(new ShippingOption("PAC", 4_990, 9), new ShippingOption("SEDEX", 8_990, 4));
    }

    public static Totals totals(long subtotal, String coupon, ShippingOption ship, Payment payment, long giftCardCents) {
        long productDiscount = "DEZ".equals(coupon) ? subtotal / 10 : 0;
        long shipping = ship == null ? 0 : "FRETEGRATIS".equals(coupon) && subtotal >= 30_000 ? 0 : ship.cents();
        long base = subtotal - productDiscount + shipping;
        long gift = Math.min(giftCardCents, base);
        long rest = base - gift;
        long pix = payment == Payment.PIX ? rest * 5 / 100 : 0;
        return new Totals(subtotal, productDiscount, shipping, gift, pix, rest - pix);
    }

    /** Até 10x sem juros, parcela mínima de R$ 30,00. */
    public static String installments(Payment payment, long total) {
        if (total == 0) return "nada a pagar";
        if (payment == null) return "escolha a forma de pagamento";
        if (payment == Payment.PIX) return "à vista no Pix: " + brl(total);
        int n = (int) Math.max(1, Math.min(10, total / 3_000));
        return n + "x de " + brl(total / n) + " sem juros";
    }
}
