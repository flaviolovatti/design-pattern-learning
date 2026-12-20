package designpatterns.architecture.specification.after;

import static designpatterns.architecture.specification.after.Specifications.leaf;

import designpatterns.architecture.specification.Order;

import java.time.LocalDate;

/** As folhas: cada fato sobre um pedido, com o texto que o cliente lê. */
public final class OrderSpecs {

    private OrderSpecs() {
    }

    public static Specification<Order> delivered() {
        return leaf("entregue", o -> o.status() == Order.Status.ENTREGUE);
    }

    public static Specification<Order> personalized() {
        return leaf("personalizado", Order::personalized);
    }

    public static Specification<Order> defectReported() {
        return leaf("com defeito reportado", Order::defectReported);
    }

    public static Specification<Order> vip() {
        return leaf("cliente VIP", Order::vip);
    }

    public static Specification<Order> deliveredWithin(int days, LocalDate today) {
        return leaf("entregue há até " + days + " dias", o -> o.daysSinceDelivery(today) <= days);
    }

    public static Specification<Order> deliveredDaysAgo(int days, LocalDate today) {
        return leaf("entregue há exatamente " + days + " dias", o -> o.daysSinceDelivery(today) == days);
    }
}
