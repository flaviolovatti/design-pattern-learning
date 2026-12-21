package designpatterns.architecture.unitofwork.before;

import designpatterns.architecture.unitofwork.Database;
import designpatterns.architecture.unitofwork.Sample.Line;

import java.util.List;

/**
 * Importação de pedidos do marketplace: o parceiro manda os itens antes do cabeçalho,
 * e o código grava na ordem em que os dados chegam.
 */
public final class MarketplaceImport {

    private final OrderRepository orders;
    private final OrderItemRepository items;

    public MarketplaceImport(Database db) {
        this.orders = new OrderRepository(db);
        this.items = new OrderItemRepository(db);
    }

    public void importOrder(String customer, String orderId, List<Line> lines) {
        for (Line line : lines) {
            items.insert(orderId, line);   // o pedido ainda não existe: a chave estrangeira recusa
        }
        orders.insert(orderId, customer);
    }
}
