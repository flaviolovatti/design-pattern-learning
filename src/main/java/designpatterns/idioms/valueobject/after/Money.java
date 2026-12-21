package designpatterns.idioms.valueobject.after;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Locale;
import java.util.Objects;

/**
 * Depois (Evans/Fowler): dinheiro como objeto de valor. Imutável, validado no construtor,
 * igual a outro quando o valor e a moeda são iguais, e cada operação devolve um Money novo.
 * Misturar moedas falha alto em vez de somar em silêncio.
 */
public final class Money implements Comparable<Money> {

    private final long cents;
    private final Currency currency;

    private Money(long cents, Currency currency) {
        this.cents = cents;
        this.currency = Objects.requireNonNull(currency, "moeda");
    }

    public static Money of(long cents, String currencyCode) {
        return new Money(cents, Currency.getInstance(currencyCode));
    }

    public static Money brl(long cents) {
        return of(cents, "BRL");
    }

    /** "0.29" vira 29 centavos exatos: BigDecimal, nunca double. */
    public static Money parse(String amount, String currencyCode) {
        BigDecimal value = new BigDecimal(amount.trim()).setScale(2, RoundingMode.UNNECESSARY);
        return new Money(value.movePointRight(2).longValueExact(), Currency.getInstance(currencyCode));
    }

    public Money plus(Money other) {
        requireSameCurrency(other);
        return new Money(Math.addExact(cents, other.cents), currency);
    }

    public Money minus(Money other) {
        requireSameCurrency(other);
        return new Money(Math.subtractExact(cents, other.cents), currency);
    }

    public Money times(Quantity qty) {
        return new Money(Math.multiplyExact(cents, qty.value()), currency);
    }

    /** Converte com a cotação dada, arredondando meio para o par (o arredondamento bancário). */
    public Money convertTo(String currencyCode, BigDecimal rate) {
        BigDecimal converted = BigDecimal.valueOf(cents).multiply(rate).setScale(0, RoundingMode.HALF_EVEN);
        return new Money(converted.longValueExact(), Currency.getInstance(currencyCode));
    }

    /**
     * Divide em partes proporcionais aos pesos, sem perder nem criar centavo: cada parte recebe
     * o piso da sua fração, e os centavos que sobram vão para as maiores frações descartadas.
     */
    public Money[] allocate(long... weights) {
        long total = 0;
        for (long w : weights) {
            if (w < 0) {
                throw new IllegalArgumentException("peso negativo: " + w);
            }
            total += w;
        }
        if (total == 0) {
            throw new IllegalArgumentException("pesos somam zero");
        }
        long[] parts = new long[weights.length];
        long[] remainders = new long[weights.length];
        long used = 0;
        for (int i = 0; i < weights.length; i++) {
            long scaled = cents * weights[i];
            parts[i] = Math.floorDiv(scaled, total);
            remainders[i] = Math.floorMod(scaled, total);
            used += parts[i];
        }
        for (long left = cents - used; left > 0; left--) {
            int best = 0;
            for (int i = 1; i < weights.length; i++) {
                if (remainders[i] > remainders[best]) {
                    best = i;
                }
            }
            parts[best]++;
            remainders[best] = -1;
        }
        Money[] out = new Money[weights.length];
        for (int i = 0; i < weights.length; i++) {
            out[i] = new Money(parts[i], currency);
        }
        return out;
    }

    /** Divide em n partes iguais: allocate com pesos 1. */
    public Money[] split(int n) {
        long[] ones = new long[n];
        java.util.Arrays.fill(ones, 1);
        return allocate(ones);
    }

    public boolean isNegative() {
        return cents < 0;
    }

    public long cents() {
        return cents;
    }

    public String currencyCode() {
        return currency.getCurrencyCode();
    }

    private void requireSameCurrency(Money other) {
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException("moedas diferentes: " + currencyCode() + " + " + other.currencyCode());
        }
    }

    @Override
    public int compareTo(Money other) {
        requireSameCurrency(other);
        return Long.compare(cents, other.cents);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Money)) {
            return false;
        }
        Money m = (Money) o;
        return cents == m.cents && currency.equals(m.currency);
    }

    @Override
    public int hashCode() {
        return Objects.hash(cents, currency);
    }

    @Override
    public String toString() {
        String symbol = currency.getCurrencyCode().equals("BRL") ? "R$" : currency.getCurrencyCode();
        return String.format(Locale.forLanguageTag("pt-BR"), "%s %,.2f", symbol, cents / 100.0);
    }
}
