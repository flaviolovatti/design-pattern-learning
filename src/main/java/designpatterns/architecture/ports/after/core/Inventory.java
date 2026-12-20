package designpatterns.architecture.ports.after.core;

/** Porta de saída: preço e estoque. Pode ser SQL, um serviço de estoque ou um Map num teste. */
public interface Inventory {

    int available(String sku);

    long unitPriceCents(String sku);

    void reserve(String sku, int quantity);
}
