package designpatterns.structural.decorator.after;

import designpatterns.structural.decorator.RateClient;

import java.io.IOException;

/** Repete só erros transitórios de I/O. Erro de negócio (moeda inválida) passa direto. */
public final class RetryingRateClient implements RateClient {

    private final RateClient inner;
    private final int maxAttempts;

    public RetryingRateClient(RateClient inner, int maxAttempts) {
        this.inner = inner;
        this.maxAttempts = maxAttempts;
    }

    @Override
    public double rate(String currency) throws Exception {
        IOException last = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return inner.rate(currency);
            } catch (IOException e) {
                last = e;
            }
        }
        throw last;
    }
}
