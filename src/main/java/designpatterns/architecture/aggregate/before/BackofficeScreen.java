package designpatterns.architecture.aggregate.before;

/** Tela de edição do back-office: escreve direto no item, porque o campo é público. */
public class BackofficeScreen {

    public void setQuantity(Order order, String sku, int qty) {
        for (OrderItem i : order.items) {
            if (i.product.sku.equals(sku)) {
                i.quantity = qty;
            }
        }
    }
}
