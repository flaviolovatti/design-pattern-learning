package designpatterns.architecture.aggregate.after;

/** Identidade do agregado Order. Outros agregados guardam isto, e não o pedido. */
public record OrderId(String value) {
    public OrderId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("OrderId vazio");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
