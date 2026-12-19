package designpatterns.behavioral.strategy.after;

import designpatterns.behavioral.strategy.Parcel;

/**
 * O requisito novo (transportadora para cargas pesadas) virou um arquivo novo.
 * Nenhuma linha de {@link Checkout} nem das outras estratégias mudou.
 * E esquecer o prazo não é possível: a classe não compila sem {@link #days}.
 */
public final class Carrier implements ShippingStrategy {
    @Override public String id() { return "TRANSPORTADORA"; }
    @Override public boolean supports(Parcel p) { return p.weightKg() >= 10; }
    @Override public long cost(Parcel p) { return Math.round(4000 + 120 * p.weightKg() + 3 * p.distanceKm() + 0.005 * p.declaredCents()); }
    @Override public int days(Parcel p) { return 3 + p.distanceKm() / 400; }
}
