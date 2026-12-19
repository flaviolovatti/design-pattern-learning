package designpatterns.behavioral.strategy.modern;

import designpatterns.behavioral.strategy.Parcel;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import java.util.function.ToLongFunction;

/**
 * MODERNO: a estratégia como dado. Um record com três funções no lugar de uma hierarquia de classes.
 *
 * <p>Bom quando as estratégias são curtas, sem estado, e você quer montá-las por configuração
 * (por exemplo, lidas de um banco ou de um feature flag). Quando a estratégia tem dependências,
 * estado ou muita lógica, a classe do pacote {@code after} continua melhor: tem nome no stack trace,
 * é fácil de testar isolada e de injetar.
 */
public record Shipping(String id,
                       ToLongFunction<Parcel> cost,
                       ToIntFunction<Parcel> days,
                       Predicate<Parcel> supports) {

    public static Shipping of(String id, ToLongFunction<Parcel> cost, ToIntFunction<Parcel> days) {
        return new Shipping(id, cost, days, p -> true);
    }

    public static final List<Shipping> DEFAULTS = List.of(
            of("PAC", p -> Math.round(1500 + 250 * p.weightKg() + 2 * p.distanceKm()), p -> 5 + p.distanceKm() / 300),
            of("SEDEX", p -> Math.round(2500 + 400 * p.weightKg() + 5 * p.distanceKm()), p -> 1 + p.distanceKm() / 600),
            new Shipping("MOTOBOY", p -> 1200 + 150L * p.distanceKm(), p -> 0, p -> p.distanceKm() <= 15 && p.weightKg() <= 8),
            of("RETIRADA", p -> 0, p -> 1)
    );

    /** Frete grátis a partir de um valor: um decorador de estratégia em uma linha. */
    public Shipping freeAbove(long thresholdCents) {
        return new Shipping(id + " (grátis ≥ R$ " + thresholdCents / 100 + ")",
                p -> p.declaredCents() >= thresholdCents ? 0 : cost.applyAsLong(p), days, supports);
    }
}
