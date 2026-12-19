package designpatterns.behavioral.strategy.after;

import designpatterns.behavioral.strategy.Parcel;

/** A regra de elegibilidade mora junto do cálculo, e não espalhada em ifs. */
public final class Motoboy implements ShippingStrategy {
    static final int MAX_KM = 15;
    static final double MAX_KG = 8;

    @Override public String id() { return "MOTOBOY"; }
    @Override public boolean supports(Parcel p) { return p.distanceKm() <= MAX_KM && p.weightKg() <= MAX_KG; }
    @Override public long cost(Parcel p) { return 1200 + 150L * p.distanceKm(); }
    @Override public int days(Parcel p) { return 0; }
}
