package designpatterns.architecture.aggregate.after;

/** Um comando que quebraria uma invariante. O agregado recusa antes de mudar qualquer coisa. */
public class DomainException extends RuntimeException {
    public DomainException(String message) {
        super(message);
    }
}
