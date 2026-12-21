package designpatterns.concurrency.futures;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * O registro de visualizações (fire-and-forget) e o log de erros da aplicação.
 * Na demo a fila de eventos está cheia, então toda visualização falha.
 */
public final class Analytics {

    private final AtomicInteger attempts = new AtomicInteger();
    private final List<String> errorLog = new ArrayList<>();

    public void trackView(String sku) {
        attempts.incrementAndGet();
        throw new IllegalStateException("fila de eventos cheia: visualização de " + sku + " descartada");
    }

    public synchronized void logError(String line) {
        errorLog.add(line);
    }

    public int attempts() {
        return attempts.get();
    }

    public synchronized List<String> errorLog() {
        return List.copyOf(errorLog);
    }
}
