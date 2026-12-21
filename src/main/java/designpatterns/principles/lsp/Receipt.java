package designpatterns.principles.lsp;

/** O resumo do checkout, igual nas três versões para dar para comparar os números. */
public record Receipt(long subtotalCents, long discountCents, long freightCents, long totalCents) {
}
