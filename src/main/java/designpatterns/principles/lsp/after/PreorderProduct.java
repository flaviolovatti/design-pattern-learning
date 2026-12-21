package designpatterns.principles.lsp.after;

/**
 * Pré-venda honesta: o lote do fornecedor é o estoque. Aceita qualquer quantidade, como o contrato pede
 * (quem fala com o fornecedor uma unidade por vez é a integração, não o carrinho), e recusa quando o lote acaba.
 */
public final class PreorderProduct implements Shippable, Discountable, Reservable {

    private final String sku;
    private final String name;
    private final long priceCents;
    private final int weightGrams;
    private final Stock batch;

    public PreorderProduct(String sku, String name, long priceCents, int weightGrams, int batch) {
        this.sku = sku;
        this.name = name;
        this.priceCents = priceCents;
        this.weightGrams = weightGrams;
        this.batch = new Stock(batch);
    }

    @Override public String sku() { return sku; }
    @Override public String name() { return name; }
    @Override public long priceCents() { return priceCents; }
    @Override public int weightGrams() { return weightGrams; }
    @Override public int available() { return batch.available(); }
    @Override public boolean reserve(int qty) { return batch.take(qty); }
}
