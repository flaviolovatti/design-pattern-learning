package designpatterns.architecture.specification.before;

import designpatterns.architecture.specification.Order;

import java.time.LocalDate;
import java.util.List;

/**
 * Job diário: "seu prazo de arrependimento termina amanhã". Em produção, um SELECT escrito à parte:
 *   WHERE status = 'ENTREGUE' AND delivered_at = :hoje - 6
 */
public final class ReminderJob {

    public List<Order> recipients(List<Order> orders, LocalDate today) {
        return orders.stream()
                .filter(o -> o.status() == Order.Status.ENTREGUE && o.daysSinceDelivery(today) == 6)
                .toList();   // personalizados também: ninguém lembrou que eles não têm arrependimento
    }
}
