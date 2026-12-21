package designpatterns.principles.lsp.after;

/** Itens que aceitam cupom. Contrato: para 0 ≤ percent ≤ 50, devolve price × (100 − percent) / 100. */
public interface Discountable extends Sellable {

    default long discountedCents(int percent) {
        if (percent < 0 || percent > 50) {
            throw new IllegalArgumentException("desconto fora da faixa: " + percent);
        }
        return priceCents() * (100 - percent) / 100;
    }
}
