package designpatterns.creational.factorymethod.modern;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.concurrent.ConcurrentHashMap;

/**
 * MODERNO (1): static factory methods, o "item 1" do Effective Java. Não é o Factory Method do GoF
 * (não há herança), mas resolve o mesmo problema de "quem cria e como", e é o que mais se usa hoje.
 *
 * <p>Comparado a um construtor, um método de fábrica estático:
 * <ul>
 *   <li>tem nome: {@code ofCents(1999)} × {@code parse("19,99")} × {@code ofReais(19.99)};</li>
 *   <li>pode devolver uma instância já existente ({@link #ZERO}, o cache de {@link #ofCents});</li>
 *   <li>pode validar e recusar antes de alocar;</li>
 *   <li>pode devolver um subtipo, sem expor qual (veja {@link ChannelRegistry}).</li>
 * </ul>
 */
public final class Money {

    public static final Money ZERO = new Money(0);
    private static final ConcurrentHashMap<Long, Money> SMALL = new ConcurrentHashMap<>();

    private final long cents;

    private Money(long cents) {
        this.cents = cents;
    }

    public static Money ofCents(long cents) {
        if (cents == 0) return ZERO;
        if (cents > 0 && cents <= 10_000) return SMALL.computeIfAbsent(cents, Money::new);  // como Integer.valueOf
        return new Money(cents);
    }

    public static Money ofReais(double reais) {
        return ofCents(BigDecimal.valueOf(reais).setScale(2, RoundingMode.HALF_EVEN).movePointRight(2).longValueExact());
    }

    /** Aceita "19,99", "R$ 1.234,50", "7". */
    public static Money parse(String text) {
        String s = text.replace("R$", "").replace(".", "").replace(",", ".").trim();
        if (s.isEmpty()) throw new IllegalArgumentException("valor vazio");
        return ofCents(new BigDecimal(s).setScale(2, RoundingMode.UNNECESSARY).movePointRight(2).longValueExact());
    }

    public long cents() {
        return cents;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Money m && m.cents == cents;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(cents);
    }

    @Override
    public String toString() {
        return designpatterns.common.Console.brl(cents);
    }
}
