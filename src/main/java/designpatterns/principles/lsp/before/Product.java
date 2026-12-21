package designpatterns.principles.lsp.before;

/**
 * A classe base que o carrinho conhece. O contrato de cada método está no javadoc,
 * e é ele que todo subtipo precisa cumprir para o carrinho funcionar com qualquer produto.
 */
public class Product {

    protected final String sku;
    protected final String name;
    protected final long priceCents;
    protected final int weightGrams;
    protected int stock;

    public Product(String sku, String name, long priceCents, int weightGrams, int stock) {
        this.sku = sku;
        this.name = name;
        this.priceCents = priceCents;
        this.weightGrams = weightGrams;
        this.stock = stock;
    }

    /** Peso para o frete. Contrato: maior que zero e nunca lança. */
    public int weightGrams() {
        return weightGrams;
    }

    /** Preço unitário com percent% de desconto (0 a 50). Contrato: price × (100 − percent) / 100. */
    public long applyDiscount(int percent) {
        if (percent < 0 || percent > 50) {
            throw new IllegalArgumentException("desconto fora da faixa: " + percent);
        }
        return priceCents * (100 - percent) / 100;
    }

    /**
     * Reserva qty unidades. Pré-condição: qty ≥ 1. Pós-condição: devolve true e o estoque cai qty,
     * ou devolve false e o estoque fica como estava.
     */
    public boolean reserveStock(int qty) {
        if (qty < 1) {
            throw new IllegalArgumentException("quantidade inválida: " + qty);
        }
        if (qty > stock) {
            return false;
        }
        stock -= qty;
        return true;
    }

    public String sku() { return sku; }
    public String name() { return name; }
    public long priceCents() { return priceCents; }
    public int stock() { return stock; }
}
