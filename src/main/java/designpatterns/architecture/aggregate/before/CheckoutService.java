package designpatterns.architecture.aggregate.before;

import designpatterns.architecture.aggregate.Database;

/**
 * Checkout com o pedido ligado por referência ao cliente e aos produtos: carrega o grafo inteiro e muda
 * três agregados numa transação só (pedido, estoque do produto, pontos do cliente).
 */
public class CheckoutService {

    public boolean checkout(Database db, Order order) {
        db.begin("checkout " + order.id);
        db.read(rowsLoaded(order));
        db.lock("orders/" + order.id);
        for (OrderItem i : order.items) {
            db.lock("products/" + i.product.sku);            // SELECT ... FOR UPDATE para conferir o estoque
            if (i.product.stock < i.quantity) {
                db.rollback();
                return false;
            }
        }
        db.lock("customers/" + order.customer.id);
        for (OrderItem i : order.items) {
            i.product.stock -= i.quantity;
        }
        order.customer.points += (int) (order.totalCents / 100);
        order.chargedCents = order.totalCents;
        order.status = "PAGO";
        db.commit();
        return true;
    }

    /** Linhas que o carregamento ansioso do grafo traz para abrir um único pedido. */
    public static int rowsLoaded(Order order) {
        int rows = 1 + order.items.size();
        for (OrderItem i : order.items) {
            rows += 1 + i.product.reviews.size();
        }
        rows += 1 + order.customer.history.size();
        for (Order past : order.customer.history) {
            rows += past.items.size();
        }
        return rows;
    }

    public static String describeGraph(Order order) {
        int reviews = order.items.stream().mapToInt(i -> i.product.reviews.size()).sum();
        int pastItems = order.customer.history.stream().mapToInt(o -> o.items.size()).sum();
        return "pedido 1, itens " + order.items.size() + ", produtos " + order.items.size() + ", avaliações " + reviews
                + ", cliente 1, histórico " + order.customer.history.size() + " pedidos e " + pastItems + " itens";
    }
}
