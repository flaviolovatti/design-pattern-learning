package designpatterns.idioms.executearound.after;

import designpatterns.idioms.executearound.Sample.Order;
import designpatterns.idioms.executearound.Sample.Status;

import java.time.Month;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Fluent Interface (Fowler): o relatório se lê como frase, e cada passo devolve um relatório novo.
 * Reaproveitar uma base não vaza filtro, e o período é obrigatório porque só in(...) leva a top(...).
 */
public final class Report {

    private final List<Order> source;
    private final Status status;
    private final Month month;

    private Report(List<Order> source, Status status, Month month) {
        this.source = source;
        this.status = status;
        this.month = month;
    }

    public static Report of(List<Order> orders) {
        return new Report(List.copyOf(orders), null, null);
    }

    public Report where(Status s) {
        return new Report(source, s, month);
    }

    public Period in(Month m) {
        return new Period(new Report(source, status, m));
    }

    /** O passo seguinte ao período: só aqui existe top(n). */
    public static final class Period {
        private final Report report;

        private Period(Report report) {
            this.report = report;
        }

        public Map<String, Long> top(int n) {
            if (n < 1) {
                throw new IllegalArgumentException("top(" + n + "): informe quantas regiões, a partir de 1");
            }
            return report.source.stream()
                    .filter(o -> report.status == null || o.status() == report.status)
                    .filter(o -> o.month() == report.month)
                    .collect(Collectors.groupingBy(Order::region, Collectors.summingLong(Order::amountCents)))
                    .entrySet().stream()
                    .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder()))
                    .limit(n)
                    .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
        }
    }
}
