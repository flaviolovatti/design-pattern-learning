package designpatterns.architecture.aggregate.after;

/** O pedido conhece o cliente só pelo id: o cliente é outro agregado, com outra transação. */
public record CustomerId(String value) {
    public CustomerId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("CustomerId vazio");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
