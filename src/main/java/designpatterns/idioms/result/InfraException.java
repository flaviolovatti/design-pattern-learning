package designpatterns.idioms.result;

/** Falha de infraestrutura (banco fora, timeout): não é erro de negócio, e continua sendo exceção nos três desenhos. */
public final class InfraException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InfraException(String message) {
        super(message);
    }
}
