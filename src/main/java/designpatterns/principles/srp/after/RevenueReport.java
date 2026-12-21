package designpatterns.principles.srp.after;

import java.util.List;

/** Do financeiro: a receita do dia é o que foi cobrado. */
public final class RevenueReport {

    public long dailyRevenueCents(List<Order> orders) {
        return orders.stream().mapToLong(Order::chargedCents).sum();
    }
}
