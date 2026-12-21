package designpatterns.architecture.acl.modern;

import designpatterns.architecture.acl.LegacyErp;
import designpatterns.architecture.acl.Sample;
import designpatterns.common.Console;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Moderno: os dois modelos como records, e a tradução como funções puras.
 * O registro do ERP vira um record tipado só com texto ({@link ErpOrder}); o domínio
 * vira records com enum ({@link Order}). O switch sobre os códigos falha alto no desconhecido.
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
    }

    /** O ERP mandou um código fora do contrato: melhor parar aqui do que adivinhar lá dentro. */
    public static final class UnknownErpCode extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public UnknownErpCode(String field, String value, String numped) {
            super(field + " \"" + value + "\" desconhecido no pedido " + numped);
        }
    }

    public static Status status(ErpOrder r) {
        return switch (r.status()) {
            case "01" -> Status.OPEN;
            case "03" -> Status.INVOICED;
            case "05" -> Status.SHIPPED;
            case "06" -> Status.DELIVERED;
            case "07" -> Status.CANCELLED_BY_CUSTOMER;
            case "08" -> Status.CANCELLED_BY_STORE;
            default -> throw new UnknownErpCode("STATUS", r.status(), r.numped());
        };
    }

    public static Order translate(ErpOrder r) {
        List<Line> lines = Arrays.stream(r.itens().split("\\|"))
                .map(i -> i.split(":"))
                .map(f -> new Line(f[0].substring(f[0].indexOf('-') + 1), Integer.parseInt(f[1]), new Money(LegacyErp.cents(f[2]))))
                .toList();
        return new Order(r.numped(), r.cliente().split(";")[0], lines, status(r), LocalDate.parse(r.dtemis(), Sample.DDMMYY));
    }

    /** A migração v1 em versão moderna, com o mesmo defeito: só dezembro, preço lido como double. */
    public static Order migrateV1(ErpOrder r) {
        Order o = translate(r);
        List<Line> lines = Arrays.stream(r.itens().split("\\|"))
                .map(i -> i.split(":"))
                .map(f -> new Line(f[0].substring(f[0].indexOf('-') + 1), Integer.parseInt(f[1]),
                        new Money((long) (Double.parseDouble(f[2].replace(".", "").replace(",", ".")) * 100))))
                .toList();
        return new Order(o.id(), o.customer(), lines, o.status(), o.issuedOn());
    }
}
