package designpatterns.principles.ocp.before;

/**
 * Uma campanha como saco de campos: o "type" diz quais deles valem.
 * Quem lê a campanha precisa saber, por fora, o que cada tipo usa.
 */
public final class Campaign {

    public String type;
    public String category;
    public int pct;
    public long minCents;
    public long offCents;

    private Campaign(String type) {
        this.type = type;
    }

    public static Campaign percent(String category, int pct) {
        Campaign c = new Campaign("PERCENT");
        c.category = category;
        c.pct = pct;
        return c;
    }

    public static Campaign buy3pay2(String category) {
        Campaign c = new Campaign("BUY3PAY2");
        c.category = category;
        return c;
    }

    public static Campaign fixed(long minCents, long offCents) {
        Campaign c = new Campaign("FIXED");
        c.minCents = minCents;
        c.offCents = offCents;
        return c;
    }

    public static Campaign freeShipping(long minCents) {
        Campaign c = new Campaign("FREE_SHIPPING");
        c.minCents = minCents;
        return c;
    }

    /** Black Friday: as faixas (5% e 10%) ficaram no DiscountCalculator; aqui só o tipo. */
    public static Campaign progressive() {
        return new Campaign("PROGRESSIVE");
    }
}
