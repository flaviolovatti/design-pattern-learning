package designpatterns.idioms.nullobject.after;

/**
 * O cupom com o seu objeto nulo (Woolf, PLoP 1996): "sem cupom" é um cupom que não desconta nada
 * e não aparece no comprovante. Quem calcula o total não pergunta se existe cupom.
 */
public interface Coupon {

    long discountCents(long subtotal);

    /** Texto para o comprovante; vazio quando não há cupom. */
    String receiptLine();

    /** A instância única de "sem cupom". Sem estado, então pode ser compartilhada. */
    Coupon NONE = new NoCoupon();

    final class Percent implements Coupon {
        private final String code;
        private final int percent;

        public Percent(String code, int percent) {
            this.code = code;
            this.percent = percent;
        }

        @Override public long discountCents(long subtotal) { return subtotal * percent / 100; }
        @Override public String receiptLine() { return " · cupom " + code; }
    }

    final class Fixed implements Coupon {
        private final String code;
        private final long cents;

        public Fixed(String code, long cents) {
            this.code = code;
            this.cents = cents;
        }

        @Override public long discountCents(long subtotal) { return Math.min(cents, subtotal); }
        @Override public String receiptLine() { return " · cupom " + code; }
    }

    /** Cumpre o contrato inteiro com o comportamento neutro: desconto zero, linha vazia. */
    final class NoCoupon implements Coupon {
        private NoCoupon() {
        }

        @Override public long discountCents(long subtotal) { return 0; }
        @Override public String receiptLine() { return ""; }
    }
}
