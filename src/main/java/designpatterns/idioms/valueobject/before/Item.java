package designpatterns.idioms.valueobject.before;

/**
 * Antes: o item do carrinho com primitivos. Preço e custo são dois long seguidos,
 * a moeda é uma String solta e a quantidade é um int qualquer.
 */
public final class Item {

    public final String sku;
    public final long priceCents;
    public final long costCents;
    public final String currency;
    public final int qty;

    public Item(String sku, long priceCents, long costCents, String currency, int qty) {
        this.sku = sku;
        this.priceCents = priceCents;
        this.costCents = costCents;
        this.currency = currency;
        this.qty = qty;
    }

    public long lineCents() {
        return priceCents * qty;
    }

    public long marginCents() {
        return (priceCents - costCents) * qty;
    }
}
