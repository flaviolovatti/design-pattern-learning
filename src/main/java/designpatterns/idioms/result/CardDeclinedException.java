package designpatterns.idioms.result;

/** O SDK do gateway lança esta exceção checada quando o banco recusa: um erro esperado, com motivo. */
public final class CardDeclinedException extends Exception {

    private static final long serialVersionUID = 1L;

    private final String reason;

    public CardDeclinedException(String reason) {
        super("cartão recusado: " + reason);
        this.reason = reason;
    }

    public String reason() {
        return reason;
    }
}
