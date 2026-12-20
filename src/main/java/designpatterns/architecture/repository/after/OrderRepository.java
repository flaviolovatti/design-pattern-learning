package designpatterns.architecture.repository.after;

import java.util.List;
import java.util.Optional;

/**
 * Uma coleção de pedidos, na linguagem do domínio. Não fala de tabela, coluna nem SQL,
 * e não tem findAll(Predicate): cada consulta que o negócio precisa tem nome.
 */
public interface OrderRepository {

    Optional<Order> findById(String id);

    List<Order> ordersOf(String customer);

    /** Soma dos pedidos não cancelados. Num banco de verdade, um SUM, sem carregar pedido nenhum. */
    long revenueCents();

    void save(Order order);
}
