package designpatterns.structural.proxy;

/** O sujeito (subject): a interface que o cliente usa, e que o proxy também implementa. */
public interface Catalog {

    record Product(String sku, String name, long cents) { }

    Product find(String sku);

    void updatePrice(String sku, long cents);
}
