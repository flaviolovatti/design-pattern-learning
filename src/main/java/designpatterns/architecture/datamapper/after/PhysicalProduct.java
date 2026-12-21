package designpatterns.architecture.datamapper.after;

/** Produto que vai pela transportadora: tem estoque e peso. */
public final class PhysicalProduct extends Product {

    private final int stock;
    private final int weightGrams;

    public PhysicalProduct(String id, String name, long priceCents, long costCents, int promoPct, int stock, int weightGrams) {
        super(id, name, priceCents, costCents, promoPct);
        this.stock = stock;
        this.weightGrams = weightGrams;
    }

    @Override
    public boolean isAvailable() {
        return stock > 0;
    }

    public int stock() { return stock; }
    public int weightGrams() { return weightGrams; }
}
