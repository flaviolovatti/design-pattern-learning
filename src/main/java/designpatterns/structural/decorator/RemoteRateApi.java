package designpatterns.structural.decorator;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;

/**
 * A implementação concreta: a "API remota" de câmbio. Falha quando mandamos (roteiro de falhas)
 * e conta quantas chamadas de rede recebeu, para a demo mostrar o efeito de cada camada.
 */
public final class RemoteRateApi implements RateClient {

    private static final Map<String, Double> RATES = Map.of("USD", 5.42, "EUR", 5.87, "GBP", 6.89);

    private final Deque<Boolean> script = new ArrayDeque<>();   // true = falha na próxima chamada
    private final long latencyMs;
    private int calls;

    public RemoteRateApi(long latencyMs) {
        this.latencyMs = latencyMs;
    }

    /** Ex.: {@code failNext(true, true)} faz as duas próximas chamadas falharem. */
    public RemoteRateApi failNext(Boolean... fails) {
        script.addAll(List.of(fails));
        return this;
    }

    @Override
    public double rate(String currency) throws IOException {
        calls++;
        try {
            Thread.sleep(latencyMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        Boolean fail = script.poll();
        if (fail != null && fail) throw new IOException("503 Service Unavailable");
        Double r = RATES.get(currency);
        if (r == null) throw new IllegalArgumentException("moeda desconhecida: " + currency);
        return r;
    }

    public int calls() {
        return calls;
    }
}
