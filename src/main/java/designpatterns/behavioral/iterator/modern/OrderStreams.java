package designpatterns.behavioral.iterator.modern;

import designpatterns.behavioral.iterator.Order;
import designpatterns.behavioral.iterator.OrdersApi;
import designpatterns.behavioral.iterator.Page;

import java.util.Objects;
import java.util.stream.Stream;

/**
 * MODERNO: a paginação como um {@link Stream} preguiçoso, sem escrever um {@code Iterator}.
 *
 * <p>{@code Stream.iterate(semente, temMais, próxima)} gera as páginas uma a uma, e {@code flatMap}
 * as achata em pedidos. Nada é buscado até uma operação terminal pedir: {@code findFirst} e {@code limit}
 * param de pedir páginas assim que têm o que precisam.
 *
 * <p>O iterador continua existindo: é o {@code Spliterator} que o JDK monta por baixo. O que some é a classe
 * com {@code hasNext}/{@code next} escrita à mão.
 */
public final class OrderStreams {

    private OrderStreams() {
    }

    public static Stream<Order> orders(OrdersApi api, int pageSize) {
        return Stream.iterate(
                        api.pageBefore(null, pageSize),
                        Objects::nonNull,
                        page -> page.nextCursor() == null ? null : api.pageBefore(page.nextCursor(), pageSize))
                .flatMap(page -> page.items().stream());
    }

    /** Pedidos agrupados por página, para quem precisa processar em lotes (gravar 50 por vez num banco). */
    public static Stream<Page> pages(OrdersApi api, int pageSize) {
        return Stream.iterate(
                api.pageBefore(null, pageSize),
                Objects::nonNull,
                page -> page.nextCursor() == null ? null : api.pageBefore(page.nextCursor(), pageSize));
    }
}
