package designpatterns.principles.lsp.before;

/** E-book: "é um produto", mas não tem peso. Quebra o contrato com uma exceção nova. */
public class DigitalProduct extends Product {

    public DigitalProduct(String sku, String name, long priceCents) {
        super(sku, name, priceCents, 0, 1_000_000);   // "estoque infinito"
    }

    @Override
    public int weightGrams() {
        throw new UnsupportedOperationException("e-book não tem peso");
    }
}
