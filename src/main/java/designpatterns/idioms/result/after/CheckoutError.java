package designpatterns.idioms.result.after;

import java.util.List;

/** Os erros de negócio do checkout, como valor: um tipo (enum) e os detalhes. Antes dos sealed, era assim. */
public final class CheckoutError {

    public enum Kind { INVALID_INPUT, OUT_OF_STOCK, DECLINED }

    private final Kind kind;
    private final List<String> details;

    private CheckoutError(Kind kind, List<String> details) {
        this.kind = kind;
        this.details = List.copyOf(details);
    }

    public static CheckoutError invalid(List<String> problems) {
        return new CheckoutError(Kind.INVALID_INPUT, problems);
    }

    public static CheckoutError outOfStock(String sku, int wanted, int available) {
        return new CheckoutError(Kind.OUT_OF_STOCK, List.of(sku + " esgotado: você pediu " + wanted + ", temos " + available));
    }

    public static CheckoutError declined(String reason) {
        return new CheckoutError(Kind.DECLINED, List.of(reason));
    }

    public Kind kind() { return kind; }

    public List<String> details() { return details; }

    @Override
    public String toString() {
        return kind + " " + details;
    }
}
