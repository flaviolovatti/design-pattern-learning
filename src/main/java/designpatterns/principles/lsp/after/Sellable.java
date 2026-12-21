package designpatterns.principles.lsp.after;

/** O que todo item vendável cumpre, sem exceção: tem sku, nome e preço maior que zero. */
public interface Sellable {

    String sku();

    String name();

    long priceCents();
}
