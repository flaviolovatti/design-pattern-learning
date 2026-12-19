package designpatterns.behavioral.observer.after;

/**
 * DEPOIS: o serviço de pedidos só publica o fato. Não sabe quem escuta.
 * A dependência inverteu: e-mail, estoque, analytics e fidelidade dependem do evento,
 * e não o contrário.
 */
public class OrderService {

    private final EventPublisher<OrderPaid> paid;

    public OrderService(EventPublisher<OrderPaid> paid) {
        this.paid = paid;
    }

    public void pay(String orderId, String customer, long cents) {
        // ... cobra o cartão, grava o pedido como PAGO ...
        paid.publish(new OrderPaid(orderId, customer, cents));
    }
}
