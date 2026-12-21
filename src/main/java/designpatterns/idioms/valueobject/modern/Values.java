package designpatterns.idioms.valueobject.modern;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Moderno: os mesmos objetos de valor como records. O construtor compacto valida e normaliza;
 * equals, hashCode e toString vêm de graça. Como um tipo novo custa uma linha, preço e custo
 * podem ter tipos diferentes, e a troca entre eles deixa de compilar.
 */
public final class Values {

    private Values() {
    }

    public record Money(long cents, Currency currency) implements Comparable<Money> {

        public Money {
            Objects.requireNonNull(currency, "moeda");
        }

        public static Money brl(long cents) {
            return new Money(cents, Currency.getInstance("BRL"));
        }

        public static Money of(long cents, String code) {
            return new Money(cents, Currency.getInstance(code));
        }

        public static Money parse(String amount, String code) {
            BigDecimal v = new BigDecimal(amount.strip()).setScale(2, RoundingMode.UNNECESSARY);
            return new Money(v.movePointRight(2).longValueExact(), Currency.getInstance(code));
        }

        public Money plus(Money o) {
            same(o);
            return new Money(Math.addExact(cents, o.cents), currency);
        }

        public Money minus(Money o) {
            same(o);
            return new Money(Math.subtractExact(cents, o.cents), currency);
        }

        public Money times(Quantity q) {
            return new Money(Math.multiplyExact(cents, q.value()), currency);
        }

        public Money convertTo(String code, BigDecimal rate) {
            long c = BigDecimal.valueOf(cents).multiply(rate).setScale(0, RoundingMode.HALF_EVEN).longValueExact();
            return new Money(c, Currency.getInstance(code));
        }

        /** Mesma garantia do clássico: as partes somam exatamente o total. */
        public List<Money> allocate(long... weights) {
            long total = Arrays.stream(weights).sum();
            if (total <= 0 || Arrays.stream(weights).anyMatch(w -> w < 0)) {
                throw new IllegalArgumentException("pesos inválidos: " + Arrays.toString(weights));
            }
            long[] parts = new long[weights.length];
            long[] rest = new long[weights.length];
            for (int i = 0; i < weights.length; i++) {
                parts[i] = Math.floorDiv(cents * weights[i], total);
                rest[i] = Math.floorMod(cents * weights[i], total);
            }
            long left = cents - Arrays.stream(parts).sum();
            for (; left > 0; left--) {
                int best = 0;
                for (int i = 1; i < rest.length; i++) {
                    if (rest[i] > rest[best]) {
                        best = i;
                    }
                }
                parts[best]++;
                rest[best] = -1;
            }
            return Arrays.stream(parts).mapToObj(p -> new Money(p, currency)).toList();
        }

        public List<Money> split(int n) {
            long[] ones = new long[n];
            Arrays.fill(ones, 1);
            return allocate(ones);
        }

        private void same(Money o) {
            if (!currency.equals(o.currency)) {
                throw new IllegalArgumentException("moedas diferentes: " + currency + " + " + o.currency);
            }
        }

        @Override
        public int compareTo(Money o) {
            same(o);
            return Long.compare(cents, o.cents);
        }

        @Override
        public String toString() {
            String symbol = currency.getCurrencyCode().equals("BRL") ? "R$" : currency.getCurrencyCode();
            return String.format(Locale.forLanguageTag("pt-BR"), "%s %,.2f", symbol, cents / 100.0);
        }
    }

    /** O CEP normaliza no construtor compacto: qualquer forma aceita vira os 8 dígitos. */
    public record Cep(String digits) {

        public Cep {
            String s = Objects.requireNonNull(digits, "CEP vazio").strip();
            if (!s.matches("\\d{5}-?\\d{3}")) {
                throw new IllegalArgumentException("CEP inválido: \"" + digits + "\"");
            }
            digits = s.replace("-", "");
        }

        public static Cep parse(String raw) {
            return new Cep(raw);
        }

        @Override
        public String toString() {
            return digits.substring(0, 5) + "-" + digits.substring(5);
        }
    }

    public record Quantity(int value) {
        public Quantity {
            if (value < 1 || value > 999) {
                throw new IllegalArgumentException("quantidade deve ser de 1 a 999: " + value);
            }
        }
    }

    /** Uma linha: o custo tem tipo próprio, e Item(sku, custo, preço, ...) não compila. */
    public record Cost(Money value) { }

    public record Item(String sku, Money price, Cost cost, Quantity qty) {

        public Money line() {
            return price.times(qty);
        }

        public Money margin() {
            return price.minus(cost.value()).times(qty);
        }
    }

    public static Money totalInBrl(List<Item> items, BigDecimal usdBrl) {
        return items.stream()
                .map(Item::line)
                .map(m -> m.currency().getCurrencyCode().equals("BRL") ? m : m.convertTo("BRL", usdBrl))
                .reduce(Money.brl(0), Money::plus);
    }
}
