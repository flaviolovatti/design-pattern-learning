package designpatterns.architecture.unitofwork.after;

import java.util.Map;

/** O estoque de um SKU. take() só muda o objeto em memória. */
public final class StockItem implements Entity {

    private final String sku;
    private int qty;

    public StockItem(String sku, int qty) {
        this.sku = sku;
        this.qty = qty;
    }

    public void take(int n) {
        if (n > qty) {
            throw new IllegalStateException(sku + " tem " + qty + ", o pedido pede " + n);
        }
        qty -= n;
    }

    public int qty() {
        return qty;
    }

    @Override
    public String table() {
        return "stock";
    }

    @Override
    public String id() {
        return sku;
    }

    @Override
    public Map<String, Object> state() {
        return Map.of("qty", qty);
    }
}
