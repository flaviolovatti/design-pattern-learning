package designpatterns.idioms.valueobject.after;

/**
 * Depois: o item com objetos de valor. Trocar a quantidade com o preço não compila mais,
 * mas preço e custo continuam sendo dois Money seguidos: essa troca o tipo não pega.
 */
public final class Item {

    private final String sku;
    private final Money price;
    private final Money cost;
    private final Quantity qty;

    public Item(String sku, Money price, Money cost, Quantity qty) {
        this.sku = sku;
        this.price = price;
        this.cost = cost;
        this.qty = qty;
    }

    public Money line() {
        return price.times(qty);
    }

    public Money margin() {
        return price.minus(cost).times(qty);
    }

    public String sku() { return sku; }
    public Money price() { return price; }
    public Money cost() { return cost; }
    public Quantity qty() { return qty; }
}
