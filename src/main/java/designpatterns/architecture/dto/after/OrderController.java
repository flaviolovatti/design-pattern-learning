package designpatterns.architecture.dto.after;

import designpatterns.architecture.dto.Database;
import designpatterns.architecture.dto.Json;
import designpatterns.architecture.dto.Order;
import designpatterns.architecture.dto.OrderItem;
import designpatterns.architecture.dto.RefactoredOrder;
import designpatterns.architecture.dto.Tracking;

import java.util.List;
import java.util.Map;

/**
 * A mesma API, agora com DTOs: carrega o que a tela precisa em lote, entrega ao assembler e serializa o DTO.
 * A entidade nunca chega ao serializador, nem na saída nem na entrada.
 */
public final class OrderController {

    private final Database db;
    private final OrderAssembler assembler = new OrderAssembler();

    public OrderController(Database db) {
        this.db = db;
    }

    /** GET /orders?customer={id}: pedidos e rastreios em duas consultas, numa chamada. */
    public String list(String customerId) {
        List<Order> orders = db.ordersOf(customerId);
        Map<String, Tracking> tracking = db.trackingsOf(shipped(orders.stream().map(o -> Map.entry(o.id(), o.status())).toList()));
        return Json.write(orders.stream().map(o -> assembler.summary(o, tracking.get(o.id()))).toList());
    }

    public String listAfterRefactor(String customerId) {
        List<RefactoredOrder> orders = db.ordersOf(customerId).stream().map(RefactoredOrder::from).toList();
        Map<String, Tracking> tracking = db.trackingsOf(shipped(orders.stream().map(o -> Map.entry(o.id(), o.state())).toList()));
        return Json.write(orders.stream().map(o -> assembler.summary(o, tracking.get(o.id()))).toList());
    }

    /** GET /orders/{id}: pedido, itens, produtos (em lote) e rastreio; uma chamada para a tela inteira. */
    public String detail(String id) {
        Order o = db.orderById(id);
        List<String> skus = o.items().stream().map(OrderItem::sku).distinct().toList();
        var products = db.productsIn(skus);
        Tracking t = o.status() == Order.Status.ENVIADO ? db.trackingOf(id).orElse(null) : null;
        return Json.write(assembler.detail(o, products, t));
    }

    /** POST /orders: o corpo vira PlaceOrderRequest; chave a mais é 400. */
    public Order place(Map<String, Object> body) {
        PlaceOrderRequest req = Json.bind(body, new PlaceOrderRequest(), true);
        Order o = assembler.newOrder("P-2001", req, db.customer(req.getCustomerId()), db.productsIn(req.getSkus()));
        db.insert(o);
        return o;
    }

    private static List<String> shipped(List<Map.Entry<String, Order.Status>> orders) {
        return orders.stream().filter(e -> e.getValue() == Order.Status.ENVIADO).map(Map.Entry::getKey).toList();
    }
}
