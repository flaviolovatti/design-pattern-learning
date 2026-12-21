package designpatterns.principles.lsp.after;

/** O tipo novo do cenário 3: garantia estendida. Só Sellable; o carrinho não muda para recebê-la. */
public record ExtendedWarranty(String sku, String name, long priceCents) implements Sellable {
}
