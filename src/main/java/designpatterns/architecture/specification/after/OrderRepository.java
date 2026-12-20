package designpatterns.architecture.specification.after;

import designpatterns.architecture.specification.Order;

import java.util.List;

/**
 * Repositório que aceita uma especificação no lugar de um método por consulta.
 * Esta implementação filtra em memória: lê todas as linhas. É o custo que o modern resolve.
 */
public final class OrderRepository {

    private final List<Order> rows;
    private int rowsRead;

    public OrderRepository(List<Order> rows) {
        this.rows = rows;
    }

    public List<Order> matching(Specification<Order> spec) {
        rowsRead += rows.size();
        return rows.stream().filter(spec::isSatisfiedBy).toList();
    }

    public int rowsRead() {
        return rowsRead;
    }
}
