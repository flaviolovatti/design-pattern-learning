package designpatterns.architecture.outbox;

import java.util.List;
import java.util.stream.Collectors;

/** Um pedido pago: id, cliente e linhas (SKU e quantidade). */
public record Order(int index, String id, String customer, List<Line> lines, long totalCents) {

    public record Line(String sku, int qty) { }

    public Order {
        lines = List.copyOf(lines);
    }

    public int units() {
        return lines.stream().mapToInt(Line::qty).sum();
    }

    /** O payload do evento OrderPaid: "SKU-3:2,SKU-5:1". */
    public String payload() {
        return lines.stream().map(l -> l.sku() + ":" + l.qty()).collect(Collectors.joining(","));
    }

    public static List<Line> parse(String payload) {
        return java.util.Arrays.stream(payload.split(","))
                .map(s -> s.split(":"))
                .map(p -> new Line(p[0], Integer.parseInt(p[1])))
                .toList();
    }
}
