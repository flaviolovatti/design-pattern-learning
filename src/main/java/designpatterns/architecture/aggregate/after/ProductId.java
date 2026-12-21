package designpatterns.architecture.aggregate.after;

/** Referência ao produto do catálogo. Nome e preço são copiados para a linha no momento da compra. */
public record ProductId(String value) {
    public ProductId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("ProductId vazio");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
