package designpatterns.architecture.optimisticlock;

/**
 * Uma linha da tabela {@code product}, como sai do banco. A coluna {@code version} existe nos dois mundos:
 * no "antes" ela só é incrementada; no "depois" ela entra no WHERE do UPDATE.
 */
public record Row(String sku, String name, String description, long priceCents, int stock, long version) {

    public Row withName(String v) {
        return new Row(sku, v, description, priceCents, stock, version);
    }

    public Row withDescription(String v) {
        return new Row(sku, name, v, priceCents, stock, version);
    }

    public Row withPrice(long v) {
        return new Row(sku, name, description, v, stock, version);
    }

    public Row withStock(int v) {
        return new Row(sku, name, description, priceCents, v, version);
    }

    public Row withVersion(long v) {
        return new Row(sku, name, description, priceCents, stock, v);
    }
}
