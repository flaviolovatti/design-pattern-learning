package designpatterns.structural.decorator.modern;

import designpatterns.structural.decorator.RateClient;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * MODERNO: decorador como função {@code RateClient → RateClient}.
 * É o mesmo pattern dos middlewares de HTTP (Express, Ktor, os filtros do Spring WebFlux):
 * cada camada é uma lambda que recebe o próximo e devolve um novo cliente.
 *
 * <p>{@link #stack} monta a pilha lida de cima para baixo, como uma lista de configuração:
 * o primeiro da lista é a camada mais externa.
 */
public final class Middleware {

    private Middleware() {
    }

    @SafeVarargs
    public static RateClient stack(RateClient core, UnaryOperator<RateClient>... outerToInner) {
        RateClient c = core;
        UnaryOperator<RateClient>[] layers = Arrays.copyOf(outerToInner, outerToInner.length);
        for (int i = layers.length - 1; i >= 0; i--) c = layers[i].apply(c);
        return c;
    }

    public static UnaryOperator<RateClient> logging(String label, Consumer<String> out) {
        return next -> currency -> {
            out.accept("[" + label + "] → " + currency);
            return next.rate(currency);
        };
    }

    public static UnaryOperator<RateClient> retry(int maxAttempts) {
        return next -> currency -> {
            for (int i = 1; ; i++) {
                try {
                    return next.rate(currency);
                } catch (IOException e) {
                    if (i == maxAttempts) throw e;
                }
            }
        };
    }

    public static UnaryOperator<RateClient> memoize() {
        return next -> {
            Map<String, Double> cache = new HashMap<>();
            return currency -> {
                Double hit = cache.get(currency);
                if (hit != null) return hit;
                double r = next.rate(currency);
                cache.put(currency, r);
                return r;
            };
        };
    }

    /** Decorador que altera o resultado: aplica o spread do banco sobre a cotação comercial. */
    public static UnaryOperator<RateClient> spread(double pct) {
        return next -> currency -> next.rate(currency) * (1 + pct);
    }
}
