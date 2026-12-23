package designpatterns.architecture.acl.after;

import designpatterns.common.Console;

import java.time.LocalDate;
import java.util.List;

/**
 * O modelo do sistema novo, na língua da loja. Nenhum código numérico, nenhuma filial,
 * nenhum texto com vírgula: só Money, OrderStatus e datas de verdade.
 */
public final class Domain {

    private Domain() {
    }

    public record Money(long cents) {
        public Money plus(Money o) {
            return new Money(cents + o.cents);
        }

        public Money times(int n) {
            return new Money(cents * n);
        }

        @Override
        public String toString() {
            return Console.brl(cents);
        }
    }

    public enum OrderStatus {
        OPEN("em aberto"), INVOICED("faturado"), SHIPPED("em transporte"), DELIVERED("entregue"),
        CANCELLED_BY_CUSTOMER("cancelado pelo cliente"), CANCELLED_BY_STORE("cancelado pela loja");

        private final String label;

        OrderStatus(String label) {
            this.label = label;
        }

        public boolean active() {
            return this != CANCELLED_BY_CUSTOMER && this != CANCELLED_BY_STORE;
        }

        public boolean cancellable() {
            return this == OPEN || this == INVOICED;
        }

        public String label() {
            return label;
        }
    }

    public enum CancelReason { CUSTOMER, STORE }

    public record Customer(String name, String street, String cep) { }

    public record Line(String sku, int qty, Money unit) {
        public Money subtotal() {
            return unit.times(qty);
        }
    }

    public record Order(String id, Customer customer, List<Line> lines, OrderStatus status, LocalDate issuedOn) {
        public Order {
            lines = List.copyOf(lines);
        }

        public Money total() {
            return lines.stream().map(Line::subtotal).reduce(new Money(0), Money::plus);
        }

        public Order withStatus(OrderStatus s) {
            return new Order(id, customer, lines, s, issuedOn);
        }

        public String summary() {
            return id + " · " + status.label() + " · " + total();
        }
    }

    public record CancelResult(boolean ok, String message) { }

    /** Uma leitura de vários pedidos: os que vieram e, com o motivo, os que ficaram de fora. */
    public record Listing(List<Order> orders, List<String> skipped) {
        public Listing {
            orders = List.copyOf(orders);
            skipped = List.copyOf(skipped);
        }
    }
}
