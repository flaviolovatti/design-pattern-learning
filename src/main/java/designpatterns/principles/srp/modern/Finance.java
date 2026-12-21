package designpatterns.principles.srp.modern;

import designpatterns.principles.srp.modern.Orders.Order;

import java.util.List;

/** O módulo do financeiro. */
public final class Finance {

    private Finance() {
    }

    public static long dailyRevenue(List<Order> orders) {
        return orders.stream().mapToLong(Order::charged).sum();
    }
}
