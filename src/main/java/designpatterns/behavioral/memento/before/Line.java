package designpatterns.behavioral.memento.before;

/** Um item da cotação. Mutável: a quantidade muda no lugar quando o cliente pede mais. */
public class Line {
    private final String sku;
    private final String description;
    private int qty;
    private final long unitCents;

    public Line(String sku, String description, int qty, long unitCents) {
        this.sku = sku;
        this.description = description;
        this.qty = qty;
        this.unitCents = unitCents;
    }

    public String getSku() { return sku; }
    public String getDescription() { return description; }
    public int getQty() { return qty; }
    public void setQty(int qty) { this.qty = qty; }
    public long getUnitCents() { return unitCents; }
}
