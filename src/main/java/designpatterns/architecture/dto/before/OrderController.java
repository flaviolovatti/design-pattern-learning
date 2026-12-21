package designpatterns.architecture.dto.before;

import designpatterns.architecture.dto.Customer;
import designpatterns.architecture.dto.Database;
import designpatterns.architecture.dto.Json;
import designpatterns.architecture.dto.Order;
import designpatterns.architecture.dto.OrderItem;
import designpatterns.architecture.dto.Lazy;
import designpatterns.architecture.dto.Product;
import designpatterns.architecture.dto.RefactoredOrder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * A API de pedidos sem DTO: devolve a entidade e recebe a entidade. O contrato com o app
 * é o que o serializador encontrar nos campos de Order, Customer, OrderItem e Product.
 */
public final class OrderController {

    private final Database db;
    private final boolean patched;

    /** patched = true é o remendo que todo time acaba aplicando: ignorar Customer.orders (o @JsonIgnore). */
    public OrderController(Database db, boolean patched) {
        this.db = db;
        this.patched = patched;
    }

    private Json json() {
        return patched ? Json.writer().ignoring(Customer.class, "orders") : Json.writer();
    }

    /** GET /orders/{id} */
    public String detail(String id) {
        return json().toJson(db.orderById(id));
    }

    /** GET /orders?customer={id} */
    public String list(String customerId) {
        return json().toJson(db.ordersOf(customerId));
    }

    /** GET /orders?customer={id} depois do refactor da entidade (placedAt → createdAt, status → state). */
    public String listAfterRefactor(String customerId) {
        return json().toJson(db.ordersOf(customerId).stream().map(RefactoredOrder::from).toList());
    }

    /** GET /orders/{id}/tracking: o app chama uma vez por pedido enviado. */
    public String tracking(String orderId) {
        return Json.write(db.trackingOf(orderId).orElse(null));
    }

    /**
     * POST /orders: o corpo vai direto para a entidade. Tudo que tiver nome de campo de Order entra,
     * inclusive status e discountCents. customerId e skus não são campos: o binder ignora e o controller lê à mão.
     */
    @SuppressWarnings("unchecked")
    public Order place(Map<String, Object> body) {
        Order o = new Order();
        o.setStatus(Order.Status.AGUARDANDO_PAGAMENTO);
        Json.bind(body, o, false);
        o.setId("P-2001");
        o.setPlacedAt("2026-12-20");
        o.setCustomer(db.customer((String) body.get("customerId")));
        List<OrderItem> items = new ArrayList<>();
        for (String sku : (List<String>) body.get("skus")) {
            Product p = db.product(sku);
            items.add(new OrderItem(sku, 1, p.priceCents(), Lazy.loaded(p)));
        }
        o.setItems(items);
        db.insert(o);
        return o;
    }
}
