package designpatterns.principles.lsp.after;

/** Itens que viajam na caixa. Contrato: weightGrams() maior que zero, nunca lança. */
public interface Shippable extends Sellable {

    int weightGrams();
}
