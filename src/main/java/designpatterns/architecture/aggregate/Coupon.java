package designpatterns.architecture.aggregate;

/** Cupom de desconto fixo com pedido mínimo. É um valor: dois cupons com os mesmos campos são o mesmo cupom. */
public record Coupon(String code, long offCents, long minCents) {

    /** R$ 50,00 de desconto em pedidos a partir de R$ 400,00. */
    public static final Coupon VALE50 = new Coupon("VALE50", 5_000, 40_000);

    public static Coupon of(String code) {
        if (!VALE50.code().equals(code)) {
            throw new IllegalArgumentException("cupom desconhecido: " + code);
        }
        return VALE50;
    }

    /** O cupom só vale com subtotal a partir do mínimo, e nunca desconta mais do que o subtotal. */
    public boolean validFor(long subtotalCents) {
        return subtotalCents >= minCents && offCents <= subtotalCents;
    }
}
