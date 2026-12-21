package designpatterns.principles.srp.after;

/**
 * O TaxCalculator depois do ticket FISCAL-482. Na vida real é o mesmo arquivo editado; aqui fica ao lado para a demo comparar.
 * A mudança mexe em dois métodos, os dois do fiscal, e nenhum outro ator usa esta classe.
 */
public class TaxCalculatorV2 extends TaxCalculator {

    /** FISCAL-482: o cupom é desconto condicionado e não reduz a base. */
    @Override
    protected long base(Line l) {
        return l.grossCents();
    }

    /** FISCAL-482: arredonda por item e soma. */
    @Override
    public long taxCents(Order o) {
        return o.lines().stream().mapToLong(l -> (base(l) * 18 + 50) / 100).sum();
    }
}
