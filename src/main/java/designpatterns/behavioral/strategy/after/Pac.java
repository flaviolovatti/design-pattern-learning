package designpatterns.behavioral.strategy.after;

import designpatterns.behavioral.strategy.Parcel;

public final class Pac implements ShippingStrategy {
    @Override public String id() { return "PAC"; }
    @Override public long cost(Parcel p) { return Math.round(1500 + 250 * p.weightKg() + 2 * p.distanceKm()); }
    @Override public int days(Parcel p) { return 5 + p.distanceKm() / 300; }
}
