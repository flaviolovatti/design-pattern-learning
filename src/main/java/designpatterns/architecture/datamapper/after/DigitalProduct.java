package designpatterns.architecture.datamapper.after;

/** Produto baixado pelo cliente: não tem estoque nem peso, tem link de download. */
public final class DigitalProduct extends Product {

    private final String downloadUrl;

    public DigitalProduct(String id, String name, long priceCents, long costCents, int promoPct, String downloadUrl) {
        super(id, name, priceCents, costCents, promoPct);
        this.downloadUrl = downloadUrl;
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    public String downloadUrl() { return downloadUrl; }
}
