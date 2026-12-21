package designpatterns.architecture.aggregate.before;

/** Carrinho: adiciona itens e recalcula o total. Não olha o status nem o limite por produto. */
public class CartService {

    public void addItem(Order order, ProductEntity product, int qty) {
        for (OrderItem i : order.items) {
            if (i.product.sku.equals(product.sku)) {
                i.quantity += qty;
                recalculate(order);
                return;
            }
        }
        OrderItem item = new OrderItem();
        item.product = product;
        item.quantity = qty;
        order.items.add(item);
        recalculate(order);
    }

    static void recalculate(Order order) {
        long sum = 0;
        for (OrderItem i : order.items) {
            sum += i.quantity * i.product.priceCents;
        }
        order.totalCents = sum - order.discountCents;
    }
}
