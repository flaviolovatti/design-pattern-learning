package designpatterns.behavioral.strategy.after;

import designpatterns.behavioral.strategy.Parcel;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * O contexto: usa as estratégias sem saber quais existem.
 *
 * <p>Recebe a lista pronta (injeção de dependência feita à mão). Em Spring seria um
 * {@code List<ShippingStrategy>} injetado com todos os beans que implementam a interface.
 */
public final class Checkout {

    public record Quote(String method, long cents, int days) {
    }

    private final List<ShippingStrategy> strategies;

    public Checkout(List<ShippingStrategy> strategies) {
        this.strategies = List.copyOf(strategies);
    }

    /** Todas as cotações possíveis para o pacote, já filtradas por elegibilidade. */
    public List<Quote> quotes(Parcel p) {
        return strategies.stream()
                .filter(s -> s.supports(p))
                .map(s -> new Quote(s.id(), s.cost(p), s.days(p)))
                .toList();
    }

    /**
     * A política de escolha também é uma estratégia: um {@link Comparator}.
     * O JDK usa Strategy em toda parte; {@code Comparator} é o exemplo mais conhecido.
     */
    public Optional<Quote> best(Parcel p, Comparator<Quote> policy) {
        return quotes(p).stream().min(policy);
    }

    public static final Comparator<Quote> CHEAPEST = Comparator.comparingLong(Quote::cents).thenComparingInt(Quote::days);
    public static final Comparator<Quote> FASTEST = Comparator.comparingInt(Quote::days).thenComparingLong(Quote::cents);

    /** "Melhor custo-benefício": cada dia de espera vale R$ 5,00 para o cliente. */
    public static final Comparator<Quote> BEST_VALUE = Comparator.comparingLong(q -> q.cents() + 500L * q.days());
}
