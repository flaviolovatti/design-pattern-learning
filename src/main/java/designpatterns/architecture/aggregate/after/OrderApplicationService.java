package designpatterns.architecture.aggregate.after;

import java.util.List;
import java.util.function.Consumer;

import designpatterns.architecture.aggregate.Coupon;
import designpatterns.architecture.aggregate.Database;
import designpatterns.architecture.aggregate.Product;

/**
 * Casos de uso do pedido. Cada um é uma transação que carrega um agregado, chama a raiz e grava.
 * Nenhum toca no estoque ou no cliente: isso acontece depois, a partir dos eventos.
 */
public final class OrderApplicationService {

    private final Database db;
    private final OrderRepository orders;

    public OrderApplicationService(Database db, OrderRepository orders) {
        this.db = db;
        this.orders = orders;
    }

    public List<OrderEvent> adicionarItem(OrderId id, String sku, int qty) {
        Product p = Product.of(sku);
        return inTransaction("comando", id, o -> o.adicionarItem(new ProductId(p.sku()), p.name(), Money.of(p.priceCents()), qty));
    }

    public List<OrderEvent> aplicarCupom(OrderId id, String code) {
        return inTransaction("comando", id, o -> o.aplicarCupom(Coupon.of(code)));
    }

    public List<OrderEvent> alterarQuantidade(OrderId id, String sku, int qty) {
        return inTransaction("comando", id, o -> o.alterarQuantidade(new ProductId(sku), qty));
    }

    public List<OrderEvent> removerPorFaltaDeEstoque(OrderId id, String sku) {
        return inTransaction("comando", id, o -> o.removerItem(new ProductId(sku)));
    }

    public List<OrderEvent> pagar(OrderId id) {
        return inTransaction("checkout", id, Order::pagar);
    }

    public List<OrderEvent> estornar(OrderId id, String reason) {
        return inTransaction("estorno", id, o -> o.estornar(reason));
    }

    private List<OrderEvent> inTransaction(String label, OrderId id, Consumer<Order> change) {
        db.begin(label + " " + id);
        try {
            Order o = orders.load(id);
            change.accept(o);   // a raiz recusa antes de mudar: numa recusa, nada foi alterado
            orders.save(o);
            db.commit();
            return o.pullEvents();
        } catch (DomainException e) {
            db.rollback();
            throw e;
        }
    }
}
