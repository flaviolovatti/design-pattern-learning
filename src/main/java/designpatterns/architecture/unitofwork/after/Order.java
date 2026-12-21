package designpatterns.architecture.unitofwork.after;

import designpatterns.architecture.unitofwork.Sample.Line;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** O pedido em memória. Ele não grava nada: muda de estado, e a unidade de trabalho decide quando escrever. */
public final class Order implements Entity {

    private final String id;
    private final String customer;
    private final List<OrderItem> items = new ArrayList<>();
    private String status = "ABERTO";

    public Order(String id, String customer) {
        this.id = id;
        this.customer = customer;
    }

    public OrderItem add(Line line) {
        OrderItem item = new OrderItem(id, line.sku(), line.qty(), line.priceCents());
        items.add(item);
        return item;
    }

    public void close() {
        if (items.isEmpty()) {
            throw new IllegalStateException(id + " não tem itens");
        }
        status = "FECHADO";
    }

    public long totalCents() {
        return items.stream().mapToLong(i -> i.qty() * i.priceCents()).sum();
    }

    @Override
    public String table() {
        return "orders";
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public Map<String, Object> state() {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("customer", customer);
        s.put("status", status);
        s.put("total_cents", totalCents());
        return s;
    }
}
