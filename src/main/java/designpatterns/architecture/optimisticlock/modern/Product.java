package designpatterns.architecture.optimisticlock.modern;

import designpatterns.architecture.optimisticlock.Row;

/**
 * O produto como valor imutável: a versão viaja junto com os dados, e editar devolve outro Product com a
 * mesma versão. Assim não tem como gravar sem dizer de qual versão a edição partiu.
 */
public record Product(String sku, String name, String description, long priceCents, int stock, long version) {

    public static Product of(Row r) {
        return new Product(r.sku(), r.name(), r.description(), r.priceCents(), r.stock(), r.version());
    }

    public Row toRow() {
        return new Row(sku, name, description, priceCents, stock, version);
    }

    public Product withDescription(String v) {
        return new Product(sku, name, v, priceCents, stock, version);
    }

    public Product withPrice(long v) {
        return new Product(sku, name, description, v, stock, version);
    }

    public Product withStock(int v) {
        return new Product(sku, name, description, priceCents, v, version);
    }

    public Product withVersion(long v) {
        return new Product(sku, name, description, priceCents, stock, v);
    }

    /** A versão no formato de um ETag HTTP: o cliente devolve no If-Match. */
    public String etag() {
        return "\"v" + version + "\"";
    }
}
