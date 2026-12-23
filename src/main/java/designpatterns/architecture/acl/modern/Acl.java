package designpatterns.architecture.acl.modern;

import designpatterns.architecture.acl.LegacyErp;
import designpatterns.architecture.acl.Sample;
import designpatterns.common.Console;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Moderno: os dois modelos como records, e a tradução como função pura que devolve um tipo selado.
 * O registro do ERP vira um record tipado só com texto ({@link ErpOrder}); o domínio vira records
 * com enum ({@link Order}). Quem traduz recebe {@link Ok} ou {@link Rejected}, e o compilador cobra os dois.
 */
public final class Acl {

    private Acl() {
    }

    /** O lado de lá: o registro do ERP, ainda em texto, só que com nome nos campos. */
    public record ErpOrder(String numped, String status, String vlrtot, String cliente, String itens, String dtemis) {
        public static ErpOrder of(Map<String, String> r) {
            return new ErpOrder(r.get("NUMPED"), r.get("STATUS"), r.get("VLRTOT"), r.get("CLIENTE"), r.get("ITENS"), r.get("DTEMIS"));
        }
    }

    public enum Status { OPEN, INVOICED, SHIPPED, DELIVERED, CANCELLED_BY_CUSTOMER, CANCELLED_BY_STORE }

    public record Money(long cents) {
        @Override
        public String toString() {
            return Console.brl(cents);
        }
    }

    public record Line(String sku, int qty, Money unit) { }

    public record Order(String id, String customer, List<Line> lines, Status status, LocalDate issuedOn) {
        public Order {
            lines = List.copyOf(lines);
        }

        public Money total() {
            return new Money(lines.stream().mapToLong(l -> l.qty() * l.unit().cents()).sum());
        }

        public boolean active() {
            return status != Status.CANCELLED_BY_CUSTOMER && status != Status.CANCELLED_BY_STORE;
        }
    }

    /** O resultado da tradução: ou o pedido do domínio, ou o motivo de ele ter ficado na fronteira. */
    public sealed interface Translation permits Ok, Rejected { }

    public record Ok(Order order) implements Translation { }

    public record Rejected(String numped, String reason) implements Translation { }

    private static final Pattern VALOR = Pattern.compile("(\\d{1,3}(\\.\\d{3})+|\\d+),\\d{2}");

    public static Translation translate(ErpOrder r) {
        Status status;
        switch (r.status()) {
            case "01" -> status = Status.OPEN;
            case "03" -> status = Status.INVOICED;
            case "05" -> status = Status.SHIPPED;
            case "06" -> status = Status.DELIVERED;
            case "07" -> status = Status.CANCELLED_BY_CUSTOMER;
            case "08" -> status = Status.CANCELLED_BY_STORE;
            default -> {
                return new Rejected(r.numped(), "STATUS \"" + r.status() + "\" desconhecido");
            }
        }
        if (!VALOR.matcher(r.vlrtot()).matches()) {
            return new Rejected(r.numped(), "VLRTOT \"" + r.vlrtot() + "\" fora do formato 1.299,00");
        }
        List<Line> lines = Arrays.stream(r.itens().split("\\|"))
                .map(i -> i.split(":"))
                .map(f -> new Line(f[0].substring(f[0].indexOf('-') + 1), Integer.parseInt(f[1]), new Money(LegacyErp.cents(f[2]))))
                .toList();
        Order o = new Order(r.numped(), r.cliente().split(";")[0], lines, status, LocalDate.parse(r.dtemis(), Sample.DDMMYY));
        if (o.total().cents() != LegacyErp.cents(r.vlrtot())) {
            return new Rejected(r.numped(), "VLRTOT " + r.vlrtot() + " não bate com os itens (" + o.total() + ")");
        }
        return new Ok(o);
    }
}
