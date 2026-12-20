package designpatterns.behavioral.templatemethod;

/**
 * Um produto do catálogo, como chega (ou deveria chegar) depois da importação.
 * Compartilhado pelas três versões para que a comparação seja só sobre o desenho do importador.
 *
 * @param sku        código do produto no fornecedor
 * @param name       nome exibido na loja
 * @param priceCents preço em centavos
 */
public record Product(String sku, String name, long priceCents) {
}
