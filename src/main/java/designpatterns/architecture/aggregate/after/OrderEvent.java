package designpatterns.architecture.aggregate.after;

import java.util.List;

/** O que aconteceu dentro do agregado e interessa a quem está fora dele (ver Domain Events, 41). */
public interface OrderEvent {

    record CouponRemoved(OrderId order, String code, String reason) implements OrderEvent { }

    record OrderPaid(OrderId order, CustomerId customer, List<Order.Line> lines, Money total) implements OrderEvent { }

    record OrderRefunded(OrderId order, Money amount, String reason) implements OrderEvent { }
}
