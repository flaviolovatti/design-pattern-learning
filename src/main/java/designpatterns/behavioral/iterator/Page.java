package designpatterns.behavioral.iterator;

import java.util.List;

/**
 * Uma página da API.
 *
 * @param items      os pedidos desta página, do mais novo para o mais antigo
 * @param nextCursor o cursor para pedir a próxima página, ou {@code null} se esta é a última
 *                   (só preenchido por {@link OrdersApi#pageBefore})
 */
public record Page(List<Order> items, String nextCursor) {
    public Page {
        items = List.copyOf(items);
    }
}
