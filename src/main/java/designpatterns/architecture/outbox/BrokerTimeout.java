package designpatterns.architecture.outbox;

/** O publish não respondeu a tempo. Pode ter gravado a mensagem ou não: quem publicou não sabe. */
public final class BrokerTimeout extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public BrokerTimeout(String id) {
        super("timeout esperando a confirmação de " + id);
    }
}
