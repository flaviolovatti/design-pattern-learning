package designpatterns.architecture.outbox;

/** O broker recusou a conexão: a mensagem com certeza não foi gravada. */
public final class BrokerUnavailable extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public BrokerUnavailable() {
        super("broker indisponível");
    }
}
