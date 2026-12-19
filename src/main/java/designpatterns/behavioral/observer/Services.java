package designpatterns.behavioral.observer;

import java.util.ArrayList;
import java.util.List;

/**
 * Os serviços que reagem a um pedido pago. São os mesmos nas três versões; o que muda é quem os chama.
 * Cada um registra o que fez em {@link #log}, para a demo mostrar a ordem e o que deixou de acontecer.
 */
public final class Services {

    public static final List<String> log = new ArrayList<>();

    public static long emailDelayMs = 150;
    public static boolean analyticsDown = false;

    private Services() {
    }

    public static void sendEmail(String orderId, long cents) {
        sleep(emailDelayMs); // SMTP lento
        record("e-mail de confirmação enviado (" + orderId + ")");
    }

    public static void reserveStock(String orderId) {
        record("estoque reservado (" + orderId + ")");
    }

    public static void trackAnalytics(String orderId, long cents) {
        if (analyticsDown) throw new IllegalStateException("analytics fora do ar (timeout)");
        record("evento de analytics enviado (" + orderId + ")");
    }

    public static void addLoyaltyPoints(String customer, long cents) {
        record("+" + cents / 100 + " pontos para " + customer);
    }

    private static synchronized void record(String s) {
        log.add(s);
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
