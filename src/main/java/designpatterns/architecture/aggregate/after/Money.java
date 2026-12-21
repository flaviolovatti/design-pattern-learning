package designpatterns.architecture.aggregate.after;

import designpatterns.common.Console;

/** Valor em centavos, nunca negativo. Value Object: igualdade pelo valor, sem identidade. */
public record Money(long cents) {

    public static final Money ZERO = new Money(0);

    public Money {
        if (cents < 0) {
            throw new IllegalArgumentException("Money negativo: " + cents);
        }
    }

    public static Money of(long cents) {
        return new Money(cents);
    }

    public Money plus(Money other) {
        return new Money(cents + other.cents);
    }

    public Money minus(Money other) {
        return new Money(cents - other.cents);
    }

    public Money times(int qty) {
        return new Money(cents * qty);
    }

    public boolean lessThan(Money other) {
        return cents < other.cents;
    }

    @Override
    public String toString() {
        return Console.brl(cents);
    }
}
