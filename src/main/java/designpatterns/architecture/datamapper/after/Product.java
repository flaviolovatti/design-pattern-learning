package designpatterns.architecture.datamapper.after;

/**
 * O produto do domínio: só regra, nenhuma referência a banco, tabela ou coluna.
 * Preço e custo em centavos; físico e digital são subclasses, com os campos que cada um tem de verdade.
 */
public abstract class Product {

    private final String id;
    private final String name;
    private final long priceCents;
    private final long costCents;
    private int promoPct;

    protected Product(String id, String name, long priceCents, long costCents, int promoPct) {
        this.id = id;
        this.name = name;
        this.priceCents = priceCents;
        this.costCents = costCents;
        this.promoPct = promoPct;
    }

    /** Preço com a promoção, nunca abaixo de 10% sobre o custo. */
    public long salePriceCents() {
        long promo = priceCents * (100 - promoPct) / 100;
        long floor = costCents * 110 / 100;
        return Math.max(promo, floor);
    }

    public void changePromo(int pct) {
        if (pct < 0 || pct > 90) {
            throw new IllegalArgumentException("promoção fora de 0..90%: " + pct);
        }
        promoPct = pct;
    }

    public abstract boolean isAvailable();

    public String id() { return id; }
    public String name() { return name; }
    public long priceCents() { return priceCents; }
    public long costCents() { return costCents; }
    public int promoPct() { return promoPct; }
}
