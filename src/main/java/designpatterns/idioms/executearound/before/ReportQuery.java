package designpatterns.idioms.executearound.before;

import designpatterns.idioms.executearound.Sample.Order;
import designpatterns.idioms.executearound.Sample.Status;

import java.time.Month;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * A consulta do relatório montada com setters. Nada obriga a informar o período,
 * limit 0 quer dizer "sem limite", e a mesma instância pode ser reaproveitada com o filtro anterior.
 */
public final class ReportQuery {

    private Status status;
    private Month month;
    private int limit;

    public void setStatus(Status status) { this.status = status; }
    public void setMonth(Month month) { this.month = month; }
    public void setLimit(int limit) { this.limit = limit; }

    /** Receita por região, maior primeiro. */
    public Map<String, Long> run(List<Order> orders) {
        Map<String, Long> byRegion = orders.stream()
                .filter(o -> status == null || o.status() == status)
                .filter(o -> month == null || o.month() == month)
                .collect(Collectors.groupingBy(Order::region, Collectors.summingLong(Order::amountCents)));
        return byRegion.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder()))
                .limit(limit == 0 ? Long.MAX_VALUE : limit)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
    }
}
