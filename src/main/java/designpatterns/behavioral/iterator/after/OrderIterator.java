package designpatterns.behavioral.iterator.after;

import designpatterns.behavioral.iterator.Order;
import designpatterns.behavioral.iterator.OrdersApi;
import designpatterns.behavioral.iterator.Page;

import java.util.Collections;
import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * DEPOIS: o iterador. Guarda a posição da travessia (a página atual e o cursor da próxima)
 * e busca a próxima página só quando a atual acaba.
 *
 * <p>É o único lugar que sabe que a coleção é paginada. O laço de paginação existe uma vez,
 * em {@link #hasNext}, e quem percorre só pergunta "tem mais?" e "me dá o próximo".
 *
 * <p>Usa a paginação por cursor: a posição é o último pedido visto, e não um número que se desloca
 * quando chegam pedidos novos (cenário 3 da demo).
 */
public final class OrderIterator implements Iterator<Order> {

    private final OrdersApi api;
    private final int pageSize;
    private Iterator<Order> current = Collections.emptyIterator();
    private String cursor;
    private boolean started;
    private boolean lastPage;

    OrderIterator(OrdersApi api, int pageSize) {
        this.api = api;
        this.pageSize = pageSize;
    }

    @Override
    public boolean hasNext() {
        while (!current.hasNext() && !lastPage) {
            Page page = api.pageBefore(started ? cursor : null, pageSize);
            started = true;
            current = page.items().iterator();
            cursor = page.nextCursor();
            lastPage = cursor == null;
        }
        return current.hasNext();
    }

    @Override
    public Order next() {
        if (!hasNext()) throw new NoSuchElementException("não há mais pedidos");
        return current.next();
    }
}
