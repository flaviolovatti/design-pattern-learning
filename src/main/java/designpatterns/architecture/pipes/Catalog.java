package designpatterns.architecture.pipes;

/** O catálogo da loja: SKU-100 a SKU-149. Qualquer outro SKU não existe. */
public final class Catalog {

    public boolean has(String sku) {
        if (!sku.matches("SKU-\\d{3}")) {
            return false;
        }
        int n = Integer.parseInt(sku.substring(4));
        return n >= 100 && n <= 149;
    }
}
