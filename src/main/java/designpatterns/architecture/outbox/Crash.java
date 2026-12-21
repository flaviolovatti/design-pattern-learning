package designpatterns.architecture.outbox;

/** O processo morreu (deploy, OOM, kill -9): nada do que vinha depois desta linha acontece. */
public final class Crash extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public Crash(String where) {
        super("processo caiu " + where);
    }
}
