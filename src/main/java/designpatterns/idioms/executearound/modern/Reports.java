package designpatterns.idioms.executearound.modern;

import designpatterns.idioms.executearound.Sample.Order;
import designpatterns.idioms.executearound.Sample.Status;

import java.time.Month;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Moderno: a interface fluente como record imutável com withers. A validação mora no construtor compacto,
 * então top(0) falha no passo que o escreveu, e o record dá equals e toString de graça para depurar.
 */
public final class Reports {

    private Reports() {
    }

    public record Report(List<Order> source, Optional<Status> status, Month month, int top) {

        public Report {
            source = List.copyOf(source);
            if (top < 1) {
                throw new IllegalArgumentException("top(" + top + "): informe quantas regiões, a partir de 1");
            }
        }

        /** Começa com o mês corrente da loja e as 3 maiores regiões: sem período nulo. */
        public static Report of(List<Order> orders, Month current) {
            return new Report(orders, Optional.empty(), current, 3);
        }

        public Report where(Status s) { return new Report(source, Optional.of(s), month, top); }
        public Report in(Month m) { return new Report(source, status, m, top); }
        public Report top(int n) { return new Report(source, status, month, n); }

        public Map<String, Long> rows() {
            return source.stream()
                    .filter(o -> status.map(s -> o.status() == s).orElse(true))
                    .filter(o -> o.month() == month)
                    .collect(Collectors.groupingBy(Order::region, Collectors.summingLong(Order::amountCents)))
                    .entrySet().stream()
                    .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder()))
                    .limit(top)
                    .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
        }

        @Override
        public String toString() {
            return "Report[" + source.size() + " pedidos, status=" + status.map(Enum::name).orElse("todos")
                    + ", mês=" + month + ", top=" + top + "]";
        }
    }
}
