package designpatterns.architecture.specification.modern;

import designpatterns.architecture.specification.Order;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Moderno: a especificação é dado (records selados), não código. A mesma árvore é avaliada
 * em memória (test), traduzida para o WHERE do banco (toSql) e explicada ao cliente (unmet).
 * O "hoje" entra na hora de usar, não na hora de montar a regra.
 */
public final class Specs {

    private Specs() {
    }

    public sealed interface Spec {
        default Spec and(Spec other) {
            return new And(this, other);
        }

        default Spec or(Spec other) {
            return new Or(this, other);
        }

        default Spec not() {
            return new Not(this);
        }

        default Spec named(String name) {
            return new Named(name, this);
        }
    }

    public record Delivered() implements Spec { }

    public record Personalized() implements Spec { }

    public record DefectReported() implements Spec { }

    public record Vip() implements Spec { }

    public record DeliveredWithin(int days) implements Spec { }

    public record DeliveredDaysAgo(int days) implements Spec { }

    public record And(Spec left, Spec right) implements Spec { }

    public record Or(Spec left, Spec right) implements Spec { }

    public record Not(Spec inner) implements Spec { }

    public record Named(String name, Spec inner) implements Spec { }

    // ---------- avaliar em memória ----------

    public static boolean test(Spec s, Order o, LocalDate today) {
        return switch (s) {
            case Delivered d -> o.status() == Order.Status.ENTREGUE;
            case Personalized p -> o.personalized();
            case DefectReported d -> o.defectReported();
            case Vip v -> o.vip();
            case DeliveredWithin(int days) -> o.daysSinceDelivery(today) <= days;
            case DeliveredDaysAgo(int days) -> o.daysSinceDelivery(today) == days;
            case And(var l, var r) -> test(l, o, today) && test(r, o, today);
            case Or(var l, var r) -> test(l, o, today) || test(r, o, today);
            case Not(var inner) -> !test(inner, o, today);
            case Named(var name, var inner) -> test(inner, o, today);
        };
    }

    public static Predicate<Order> predicate(Spec s, LocalDate today) {
        return o -> test(s, o, today);
    }

    // ---------- traduzir para SQL ----------

    public static String toSql(Spec s, LocalDate today) {
        return switch (s) {
            case Delivered d -> "status = 'ENTREGUE'";
            case Personalized p -> "personalized";
            case DefectReported d -> "defect_reported";
            case Vip v -> "customer_vip";
            case DeliveredWithin(int days) -> "delivered_at >= DATE '" + today.minusDays(days) + "'";
            case DeliveredDaysAgo(int days) -> "delivered_at = DATE '" + today.minusDays(days) + "'";
            case And(var l, var r) -> toSql(l, today) + " AND " + toSql(r, today);
            case Or(var l, var r) -> "(" + toSql(l, today) + " OR " + toSql(r, today) + ")";
            case Not(var inner) -> "NOT " + toSql(inner, today);
            case Named(var name, var inner) -> "(" + toSql(inner, today) + ")";
        };
    }

    // ---------- explicar ----------

    public static String describe(Spec s) {
        return switch (s) {
            case Delivered d -> "entregue";
            case Personalized p -> "personalizado";
            case DefectReported d -> "com defeito reportado";
            case Vip v -> "cliente VIP";
            case DeliveredWithin(int days) -> "entregue há até " + days + " dias";
            case DeliveredDaysAgo(int days) -> "entregue há exatamente " + days + " dias";
            case And(var l, var r) -> describe(l) + " e " + describe(r);
            case Or(var l, var r) -> "(" + describe(l) + ") ou (" + describe(r) + ")";
            case Not(var inner) -> "não " + describe(inner);
            case Named(var name, var inner) -> name;
        };
    }

    public static List<String> unmet(Spec s, Order o, LocalDate today) {
        if (test(s, o, today)) {
            return List.of();
        }
        return switch (s) {
            case And(var l, var r) -> concat(unmet(l, o, today), unmet(r, o, today));
            case Or(var l, var r) -> concat(unmet(l, o, today), unmet(r, o, today));
            case Named(var name, var inner) -> List.of(name + ": " + String.join(", ", unmet(inner, o, today)));
            default -> List.of(describe(s));   // folhas e Not: a própria regra é o que faltou
        };
    }

    private static List<String> concat(List<String> a, List<String> b) {
        List<String> out = new ArrayList<>(a);
        out.addAll(b);
        return out;
    }

    /** Os campos que a regra lê: útil para criar o índice certo no banco. */
    public static String columns(Spec s) {
        List<String> cols = new ArrayList<>();
        collect(s, cols);
        return cols.stream().distinct().collect(Collectors.joining(", "));
    }

    private static void collect(Spec s, List<String> out) {
        switch (s) {
            case Delivered d -> out.add("status");
            case Personalized p -> out.add("personalized");
            case DefectReported d -> out.add("defect_reported");
            case Vip v -> out.add("customer_vip");
            case DeliveredWithin w -> out.add("delivered_at");
            case DeliveredDaysAgo a -> out.add("delivered_at");
            case And(var l, var r) -> { collect(l, out); collect(r, out); }
            case Or(var l, var r) -> { collect(l, out); collect(r, out); }
            case Not(var inner) -> collect(inner, out);
            case Named(var name, var inner) -> collect(inner, out);
        }
    }
}
