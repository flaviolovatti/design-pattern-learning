package designpatterns.principles.lsp.after;

/** E-book: aceita cupom, e só. Não promete peso nem estoque, então não tem como quebrar essas promessas. */
public final class DigitalProduct implements Discountable {

    private final String sku;
    private final String name;
    private final long priceCents;

    public DigitalProduct(String sku, String name, long priceCents) {
        this.sku = sku;
        this.name = name;
        this.priceCents = priceCents;
    }

    @Override public String sku() { return sku; }
    @Override public String name() { return name; }
    @Override public long priceCents() { return priceCents; }
}
