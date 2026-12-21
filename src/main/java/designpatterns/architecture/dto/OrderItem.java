package designpatterns.architecture.dto;

/** Item do pedido. O produto vem preguiçoso: uma consulta por item, na primeira vez que alguém olha. */
public final class OrderItem {

    private final String sku;
    private final int qty;
    private final long unitPriceCents;
    private final Lazy<Product> product;

    public OrderItem(String sku, int qty, long unitPriceCents, Lazy<Product> product) {
        this.sku = sku;
        this.qty = qty;
        this.unitPriceCents = unitPriceCents;
        this.product = product;
    }

    public String sku() { return sku; }
    public int qty() { return qty; }
    public long unitPriceCents() { return unitPriceCents; }
    public Product product() { return product.get(); }
}
