package designpatterns.architecture.unitofwork.after;

import java.util.Map;

/** O carrinho, que deixa de existir quando vira pedido. */
public record Cart(String customer, int items) implements Entity {

    @Override
    public String table() {
        return "carts";
    }

    @Override
    public String id() {
        return customer;
    }

    @Override
    public Map<String, Object> state() {
        return Map.of("items", items);
    }
}
