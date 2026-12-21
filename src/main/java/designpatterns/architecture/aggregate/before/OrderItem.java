package designpatterns.architecture.aggregate.before;

/** Item do pedido anêmico: campos públicos, qualquer um muda a quantidade. */
public class OrderItem {
    public ProductEntity product;
    public int quantity;
}
