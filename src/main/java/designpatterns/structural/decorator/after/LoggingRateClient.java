package designpatterns.structural.decorator.after;

import designpatterns.structural.decorator.RateClient;

import java.util.function.Consumer;

/**
 * DEPOIS: cada decorador implementa a mesma interface e guarda o objeto que decora.
 * Faz a sua parte e repassa. Pode embrulhar qualquer {@link RateClient}, inclusive outro decorador.
 */
public final class LoggingRateClient implements RateClient {

    private final RateClient inner;
    private final String label;
    private final Consumer<String> out;

    public LoggingRateClient(RateClient inner, String label, Consumer<String> out) {
        this.inner = inner;
        this.label = label;
        this.out = out;
    }

    @Override
    public double rate(String currency) throws Exception {
        out.accept("[" + label + "] → rate(" + currency + ")");
        try {
            double r = inner.rate(currency);
            out.accept("[" + label + "] ← " + r);
            return r;
        } catch (Exception e) {
            out.accept("[" + label + "] ✗ " + e.getMessage());
            throw e;
        }
    }
}
