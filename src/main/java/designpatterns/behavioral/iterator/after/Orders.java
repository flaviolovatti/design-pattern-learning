package designpatterns.behavioral.iterator.after;

import designpatterns.behavioral.iterator.Order;
import designpatterns.behavioral.iterator.OrdersApi;

import java.util.Iterator;

/**
 * O agregado: "os pedidos da API", como algo que se percorre com for-each.
 *
 * <p>Cada chamada a {@link #iterator()} devolve um iterador novo, com a sua própria posição.
 * Duas travessias ao mesmo tempo não interferem uma na outra.
 */
public final class Orders implements Iterable<Order> {

    private final OrdersApi api;
    private final int pageSize;

    public Orders(OrdersApi api, int pageSize) {
        this.api = api;
        this.pageSize = pageSize;
    }

    @Override
    public Iterator<Order> iterator() {
        return new OrderIterator(api, pageSize);
    }
}
