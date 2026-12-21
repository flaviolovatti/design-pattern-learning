package designpatterns.architecture.aggregate;

import java.util.Map;

/** Catálogo fixo da demo: três produtos, preço em centavos. */
public record Product(String sku, String name, long priceCents) {

    public static final Product FONE = new Product("FONE", "Fone", 19_990);
    public static final Product CABO = new Product("CABO", "Cabo", 2_990);
    public static final Product CAPA = new Product("CAPA", "Capa", 5_990);

    private static final Map<String, Product> BY_SKU = Map.of("FONE", FONE, "CABO", CABO, "CAPA", CAPA);

    public static Product of(String sku) {
        Product p = BY_SKU.get(sku);
        if (p == null) {
            throw new IllegalArgumentException("produto desconhecido: " + sku);
        }
        return p;
    }
}
