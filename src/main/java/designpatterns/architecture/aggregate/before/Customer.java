package designpatterns.architecture.aggregate.before;

import java.util.ArrayList;
import java.util.List;

/** Cliente com pontos de fidelidade e o histórico de pedidos, que vem junto quando o pedido é carregado. */
public class Customer {
    public String id;
    public int points;
    public List<Order> history = new ArrayList<>();
}
