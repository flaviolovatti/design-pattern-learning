package designpatterns.principles.lsp.after;

/** Vale-presente: vai na caixa e tem estoque, mas não é Discountable. A regra fiscal virou ausência de método. */
public final class GiftCard implements Shippable, Reservable {

    private final String sku;
    private final String name;
    private final long priceCents;
    private final int weightGrams;
    private final Stock stock;

    public GiftCard(String sku, String name, long priceCents, int weightGrams, int stock) {
        this.sku = sku;
        this.name = name;
        this.priceCents = priceCents;
        this.weightGrams = weightGrams;
        this.stock = new Stock(stock);
    }

    @Override public String sku() { return sku; }
    @Override public String name() { return name; }
    @Override public long priceCents() { return priceCents; }
    @Override public int weightGrams() { return weightGrams; }
    @Override public int available() { return stock.available(); }
    @Override public boolean reserve(int qty) { return stock.take(qty); }
}
