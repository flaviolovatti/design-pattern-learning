package designpatterns.architecture.aggregate.before;

/** O estoque avisa que um produto acabou e tira o item do pedido. O total e o cupom ficam para quem vier depois. */
public class StockService {

    public void outOfStock(Order order, String sku) {
        order.items.removeIf(i -> i.product.sku.equals(sku));
    }
}
