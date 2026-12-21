package designpatterns.architecture.outbox;

/** O broker recusou a mensagem de vez (tamanho, formato): tentar de novo não adianta. */
public final class BrokerRejected extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public BrokerRejected(String reason) {
        super(reason);
    }
}
