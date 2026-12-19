package designpatterns.behavioral.strategy.after;

import designpatterns.behavioral.strategy.Parcel;

public final class Pickup implements ShippingStrategy {
    @Override public String id() { return "RETIRADA"; }
    @Override public long cost(Parcel p) { return 0; }
    @Override public int days(Parcel p) { return 1; }
}
