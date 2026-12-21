package designpatterns.principles.lsp.before;

/** Vale-presente: a regra fiscal proíbe desconto, e o subtipo resolve isso lançando. Exceção nova no contrato. */
public class GiftCard extends Product {

    public GiftCard(String sku, String name, long priceCents, int weightGrams, int stock) {
        super(sku, name, priceCents, weightGrams, stock);
    }

    @Override
    public long applyDiscount(int percent) {
        throw new UnsupportedOperationException("vale-presente não aceita desconto");
    }
}
