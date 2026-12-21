package designpatterns.principles.srp.after;

/**
 * Do fiscal, e só do fiscal: a base de cálculo e o arredondamento do ICMS.
 * A base é um conceito fiscal com método próprio; ela começa igual ao valor cobrado, mas não é o valor cobrado.
 */
public class TaxCalculator {

    protected long base(Line l) {
        return l.chargedCents();
    }

    /** ICMS de 18% sobre o total do pedido, arredondado uma vez. */
    public long taxCents(Order o) {
        long base = o.lines().stream().mapToLong(this::base).sum();
        return (base * 18 + 50) / 100;
    }

    public long baseCents(Order o) {
        return o.lines().stream().mapToLong(this::base).sum();
    }
}
