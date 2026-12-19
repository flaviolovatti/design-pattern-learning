package designpatterns.behavioral.strategy.after;

import designpatterns.behavioral.strategy.Parcel;

/**
 * Estratégia com configuração própria: o desconto de contrato varia por cliente.
 * É aqui que uma classe vale mais do que uma lambda: ela carrega estado e tem nome.
 */
public final class Sedex implements ShippingStrategy {

    private final double contractDiscount;

    public Sedex() {
        this(0.0);
    }

    public Sedex(double contractDiscount) {
        if (contractDiscount < 0 || contractDiscount >= 1) throw new IllegalArgumentException("desconto em [0, 1)");
        this.contractDiscount = contractDiscount;
    }

    @Override public String id() { return contractDiscount == 0 ? "SEDEX" : "SEDEX (contrato)"; }

    @Override
    public long cost(Parcel p) {
        double base = 2500 + 400 * p.weightKg() + 5 * p.distanceKm();
        return Math.round(base * (1 - contractDiscount));
    }

    @Override public int days(Parcel p) { return 1 + p.distanceKm() / 600; }
}
