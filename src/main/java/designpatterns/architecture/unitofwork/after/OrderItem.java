package designpatterns.architecture.unitofwork.after;

import java.util.Map;

/** Um item do pedido. Depende do pedido no banco (chave estrangeira), e é o commit que respeita isso. */
public record OrderItem(String orderId, String sku, int qty, long priceCents) implements Entity {

    @Override
    public String table() {
        return "order_items";
    }

    @Override
    public String id() {
        return orderId + "/" + sku;
    }

    @Override
    public Map<String, Object> state() {
        return Map.of("order_id", orderId, "sku", sku, "qty", qty, "price_cents", priceCents);
    }
}
