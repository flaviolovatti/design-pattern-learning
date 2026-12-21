package designpatterns.architecture.unitofwork.before;

import designpatterns.architecture.unitofwork.Database;
import designpatterns.architecture.unitofwork.Mailer;
import designpatterns.architecture.unitofwork.Sample.Line;

import java.util.List;

/**
 * Fecha o pedido chamando cada repositório na hora em que precisa. Não há transação:
 * se um passo falha, os anteriores já estão gravados, e o e-mail já saiu.
 */
public final class CheckoutService {

    private final OrderRepository orders;
    private final OrderItemRepository items;
    private final StockRepository stock;
    private final LoyaltyRepository loyalty;
    private final CartRepository carts;
    private final Mailer mailer;

    public CheckoutService(Database db, Mailer mailer) {
        this.orders = new OrderRepository(db);
        this.items = new OrderItemRepository(db);
        this.stock = new StockRepository(db);
        this.loyalty = new LoyaltyRepository(db);
        this.carts = new CartRepository(db);
        this.mailer = mailer;
    }

    public void close(String customer, String orderId, List<Line> lines) {
        orders.insert(orderId, customer);
        long total = 0;
        for (Line line : lines) {
            items.insert(orderId, line);
            total += line.subtotal();
            orders.updateTotal(orderId, total);          // o mesmo pedido, gravado de novo a cada item
        }
        for (Line line : lines) {
            stock.decrement(line.sku(), line.qty());
        }
        orders.updateStatus(orderId, "FECHADO");         // e mais uma vez
        mailer.send(customer, "Pedido " + orderId + " confirmado");
        loyalty.credit(customer, (int) (total / 100));   // se falhar aqui, tudo acima já está gravado
        carts.delete(customer);
    }
}
