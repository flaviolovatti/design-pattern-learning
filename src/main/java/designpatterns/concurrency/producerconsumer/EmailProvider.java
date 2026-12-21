package designpatterns.concurrency.producerconsumer;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * O provedor de e-mail de mentira: aceita no máximo {@code connections} envios simultâneos e responde 429 ao excedente.
 * Para a demo ser determinística, ele tem dois modos:
 * <ul>
 *   <li>{@link #gated}: quem foi aceito fica preso até a demo chamar {@link #open()}, então os primeiros
 *       {@code connections} entram e todo o resto é recusado, sempre com os mesmos números;</li>
 *   <li>{@link #slow}: cada envio leva {@code millis} de verdade e sai.</li>
 * </ul>
 */
public final class EmailProvider {

    private final int connections;
    private final long millis;
    private final CountDownLatch gate;
    private final AtomicInteger inFlight = new AtomicInteger();
    private final AtomicInteger peak = new AtomicInteger();
    private final AtomicInteger attempts = new AtomicInteger();
    private final AtomicInteger sent = new AtomicInteger();
    private final AtomicInteger rejected = new AtomicInteger();

    private EmailProvider(int connections, long millis, boolean gated) {
        this.connections = connections;
        this.millis = millis;
        this.gate = gated ? new CountDownLatch(1) : null;
    }

    public static EmailProvider gated(int connections) {
        return new EmailProvider(connections, 0, true);
    }

    public static EmailProvider slow(int connections, long millis) {
        return new EmailProvider(connections, millis, false);
    }

    /** Envia o e-mail do trabalho; devolve false quando o provedor responde 429 (conexões esgotadas). */
    public boolean send(Job job) throws InterruptedException {
        int now = inFlight.incrementAndGet();
        attempts.incrementAndGet();
        if (now > connections) {
            inFlight.decrementAndGet();
            rejected.incrementAndGet();
            return false;
        }
        peak.accumulateAndGet(now, Math::max);
        try {
            if (gate != null) gate.await(); else Thread.sleep(millis);
            sent.incrementAndGet();
            return true;
        } finally {
            inFlight.decrementAndGet();
        }
    }

    public void open() {
        if (gate != null) gate.countDown();
    }

    public int attempts() { return attempts.get(); }
    public int sent() { return sent.get(); }
    public int rejected() { return rejected.get(); }
    public int peakInFlight() { return peak.get(); }
    public int connections() { return connections; }
}
