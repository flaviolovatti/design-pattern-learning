package designpatterns.architecture.aggregate.after;

/**
 * Entidade local do agregado: tem identidade (o produto) só dentro do pedido e não existe fora dele.
 * Package-private: quem está fora do pacote nunca segura uma OrderLine, só a foto {@link Order.Line}.
 */
final class OrderLine {

    private final ProductId product;
    private final String name;
    private final Money unitPrice;
    private int quantity;

    OrderLine(ProductId product, String name, Money unitPrice, int quantity) {
        this.product = product;
        this.name = name;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    ProductId product() {
        return product;
    }

    String name() {
        return name;
    }

    int quantity() {
        return quantity;
    }

    void changeQuantity(int quantity) {
        this.quantity = quantity;
    }

    Money amount() {
        return unitPrice.times(quantity);
    }

    Order.Line view() {
        return new Order.Line(product, name, unitPrice, quantity);
    }
}
