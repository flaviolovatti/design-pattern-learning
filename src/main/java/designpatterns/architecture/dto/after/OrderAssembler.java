package designpatterns.architecture.dto.after;

import designpatterns.architecture.dto.Customer;
import designpatterns.architecture.dto.Lazy;
import designpatterns.architecture.dto.Order;
import designpatterns.architecture.dto.OrderItem;
import designpatterns.architecture.dto.Product;
import designpatterns.architecture.dto.RefactoredOrder;
import designpatterns.architecture.dto.Tracking;

import java.util.List;
import java.util.Map;

/**
 * O assembler (Fowler): o único lugar que conhece a entidade e o DTO ao mesmo tempo.
 * Monta DTOs a partir do agregado e entidades a partir do pedido de entrada.
 * Quando a entidade muda, muda aqui, e o JSON fica igual.
 */
public final class OrderAssembler {

    public OrderSummaryDto summary(Order o, Tracking t) {
        return summary(o.id(), o.placedAt(), o.status(), o.totalCents(), o.itemCount(), t);
    }

    /** Depois do refactor da entidade: só estes dois getters mudaram de nome. */
    public OrderSummaryDto summary(RefactoredOrder o, Tracking t) {
        return summary(o.id(), o.createdAt(), o.state(), o.totalCents(), o.itemCount(), t);
    }

    private OrderSummaryDto summary(String id, String placedAt, Order.Status status, long total, int count, Tracking t) {
        OrderSummaryDto d = new OrderSummaryDto();
        d.setId(id);
        d.setPlacedAt(placedAt);
        d.setStatus(status.name());
        d.setTotalCents(total);
        d.setItemCount(count);
        d.setTrackingStatus(t == null ? null : t.status());
        return d;
    }

    /** Os produtos chegam já carregados em lote: o assembler não dispara consulta nenhuma. */
    public OrderDetailDto detail(Order o, Map<String, Product> products, Tracking t) {
        OrderDetailDto d = new OrderDetailDto();
        d.setId(o.id());
        d.setPlacedAt(o.placedAt());
        d.setStatus(o.status().name());
        d.setCustomerName(o.customer().name());
        d.setAddress(o.address());
        d.setItems(o.items().stream().map(i -> {
            OrderDetailDto.Line l = new OrderDetailDto.Line();
            l.setName(products.get(i.sku()).name());
            l.setQty(i.qty());
            l.setUnitPriceCents(i.unitPriceCents());
            return l;
        }).toList());
        d.setDiscountCents(o.discountCents());
        d.setTotalCents(o.totalCents());
        if (t != null) {
            OrderDetailDto.TrackingDto td = new OrderDetailDto.TrackingDto();
            td.setCarrier(t.carrier());
            td.setCode(t.code());
            td.setStatus(t.status());
            td.setLastEvent(t.lastEvent());
            d.setTracking(td);
        }
        return d;
    }

    /** O caminho inverso: status e desconto são decididos aqui, no servidor, e não pelo app. */
    public Order newOrder(String id, PlaceOrderRequest req, Customer c, Map<String, Product> products) {
        Order o = new Order();
        o.setId(id);
        o.setPlacedAt("2026-12-20");
        o.setStatus(Order.Status.AGUARDANDO_PAGAMENTO);
        o.setCustomer(c);
        o.setAddress(req.getAddress());
        List<OrderItem> items = req.getSkus().stream()
                .map(s -> new OrderItem(s, 1, products.get(s).priceCents(), Lazy.loaded(products.get(s)))).toList();
        o.setItems(items);
        return o;
    }
}
