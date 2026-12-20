package designpatterns.architecture.ports;

import java.util.LinkedHashMap;
import java.util.Map;

/** Os quatro produtos da loja e o estoque com que cada cenário começa. */
public final class Catalog {

    private Catalog() {
    }

    public record Product(String sku, String name, long priceCents) {
    }

    public static final Map<String, Product> PRODUCTS = Map.of(
            "FONE", new Product("FONE", "Fone Bluetooth", 18990),
            "CAPA", new Product("CAPA", "Capa de celular", 5990),
            "CANECA", new Product("CANECA", "Caneca", 3990),
            "MOCHILA", new Product("MOCHILA", "Mochila", 19990));

    public static Map<String, Integer> initialStock() {
        Map<String, Integer> stock = new LinkedHashMap<>();
        stock.put("FONE", 5);
        stock.put("CAPA", 10);
        stock.put("CANECA", 3);
        stock.put("MOCHILA", 0);
        return stock;
    }
}
