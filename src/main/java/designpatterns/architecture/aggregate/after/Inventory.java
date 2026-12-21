package designpatterns.architecture.aggregate.after;

import java.util.HashSet;
import java.util.Set;

/** Agregado Estoque, um por produto. Sabe quais pedidos já reservou, para um evento repetido não reservar duas vezes. */
public final class Inventory {

    private final ProductId product;
    private int available;
    private final Set<OrderId> reserved = new HashSet<>();

    public Inventory(ProductId product, int available) {
        this.product = product;
        this.available = available;
    }

    public boolean reservar(OrderId order, int qty) {
        if (reserved.contains(order)) {
            return true;
        }
        if (available < qty) {
            return false;
        }
        available -= qty;
        reserved.add(order);
        return true;
    }

    public ProductId product() {
        return product;
    }

    public int available() {
        return available;
    }
}
