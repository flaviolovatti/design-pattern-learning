package designpatterns.structural.proxy;

import java.util.HashMap;
import java.util.Map;

/**
 * O sujeito real: o catálogo num serviço remoto. Conectar custa 200 ms (TLS, pool, aquecimento);
 * cada chamada custa 25 ms. Conta conexões e chamadas para a demo.
 */
public final class RemoteCatalog implements Catalog {

    public static int connections;
    public static int calls;

    private final Map<String, Product> data = new HashMap<>(Map.of(
            "FONE-01", new Product("FONE-01", "Fone Bluetooth", 19_990),
            "CABO-02", new Product("CABO-02", "Cabo USB-C", 4_990)));

    public RemoteCatalog() {
        connections++;
        sleep(200);
    }

    @Override
    public Product find(String sku) {
        calls++;
        sleep(25);
        return data.get(sku);
    }

    @Override
    public void updatePrice(String sku, long cents) {
        calls++;
        sleep(25);
        data.computeIfPresent(sku, (k, p) -> new Product(k, p.name(), cents));
    }

    static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
