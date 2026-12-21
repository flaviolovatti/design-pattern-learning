package designpatterns.principles.dip.after.domain;

import designpatterns.principles.dip.Cart;
import designpatterns.principles.dip.Promise;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * A regra de prazo e frete, dependendo só de abstrações: o relógio e as cotações chegam pelo construtor.
 * Os números do negócio (corte, frete grátis, tabela fixa) são política, e moram aqui.
 */
public final class ShippingPolicy {

    public static final LocalTime CUTOFF = LocalTime.of(14, 0);
    public static final long FREE_SHIPPING_CENTS = 29_900;
    public static final long FIXED_TABLE_CENTS = 3_490;

    private final Clock clock;
    private final ShippingQuotes quotes;

    public ShippingPolicy(Clock clock, ShippingQuotes quotes) {
        this.clock = clock;
        this.quotes = quotes;
    }

    public Promise promise(Cart cart) {
        LocalDateTime now = LocalDateTime.now(clock);
        boolean today = now.toLocalTime().isBefore(CUTOFF);
        var shipDate = today ? now.toLocalDate() : now.toLocalDate().plusDays(1);
        if (cart.totalCents() >= FREE_SHIPPING_CENTS) {
            return new Promise(shipDate, today, 0, "frete grátis");
        }
        try {
            return new Promise(shipDate, today, quotes.quoteCents(cart.cep(), cart.weightGrams()), quotes.carrier());
        } catch (ShippingQuotes.Unavailable e) {
            return new Promise(shipDate, today, FIXED_TABLE_CENTS, "tabela fixa");
        }
    }
}
