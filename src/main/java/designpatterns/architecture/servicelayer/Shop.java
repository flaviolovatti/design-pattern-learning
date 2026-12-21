package designpatterns.architecture.servicelayer;

import static designpatterns.common.Console.brl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * O mundo da demo: a tabela de pedidos, as reservas de estoque, o gateway de pagamento, a caixa de e-mails
 * e a auditoria, com um log de cada passo. A transação desfaz o que é do banco (pedidos, reservas, auditoria);
 * o estorno no gateway e o e-mail são efeitos externos e não voltam com rollback, como na vida real.
 */
public final class Shop {

    /** Uma linha da tabela orders. Campos públicos de propósito: no "antes", qualquer um mexe neles. */
    public static final class OrderRow {
        public final String id;
        public final String customer;
        public final String sku;
        public final long totalCents;
        public final int hoursOld;
        public final boolean shipped;
        public Status status;
        public int reservedUnits;

        public OrderRow(String id, String customer, String sku, long totalCents, int hoursOld, Status status, int reservedUnits) {
            this.id = id;
            this.customer = customer;
            this.sku = sku;
            this.totalCents = totalCents;
            this.hoursOld = hoursOld;
            this.status = status;
            this.reservedUnits = reservedUnits;
            this.shipped = status == Status.ENVIADO;
        }

        OrderRow copy() {
            return new OrderRow(id, customer, sku, totalCents, hoursOld, status, reservedUnits);
        }
    }

    /** O gateway não respondeu ao estorno. */
    public static final class GatewayDown extends RuntimeException {
        @java.io.Serial
        private static final long serialVersionUID = 1L;

        public GatewayDown(String orderId) {
            super("gateway de pagamento fora do ar ao estornar " + orderId);
        }
    }

    private final Map<String, OrderRow> orders = new LinkedHashMap<>();
    private final Map<String, Long> charges = new LinkedHashMap<>();
    private final Map<String, Long> refunds = new LinkedHashMap<>();
    private final List<String> emails = new ArrayList<>();
    private final List<String> audit = new ArrayList<>();
    private final List<String> trace = new ArrayList<>();
    private int failingRefunds;
    private Map<String, OrderRow> snapshot;
    private int auditMark;

    // ---------- banco ----------

    public void add(OrderRow row, boolean charged) {
        orders.put(row.id, row);
        if (charged) {
            charges.put(row.id, row.totalCents);
        }
    }

    public OrderRow order(String id) {
        return orders.get(id);
    }

    public List<OrderRow> orders() {
        return List.copyOf(orders.values());
    }

    public void updateStatus(String id, Status status) {
        trace("UPDATE orders SET status = '" + status + "' WHERE id = '" + id + "'");
        orders.get(id).status = status;
    }

    /** Devolve a reserva do pedido ao estoque disponível; retorna quantas unidades voltaram. */
    public int releaseReservation(String id) {
        OrderRow r = orders.get(id);
        int n = r.reservedUnits;
        trace("UPDATE stock SET reserved = reserved - " + n + " WHERE sku = '" + r.sku + "'");
        r.reservedUnits = 0;
        return n;
    }

    public void audit(String line) {
        trace("INSERT INTO audit (" + line + ")");
        audit.add(line);
    }

    // ---------- transação ----------

    public void begin() {
        trace("BEGIN");
        snapshot = new LinkedHashMap<>();
        orders.forEach((k, v) -> snapshot.put(k, v.copy()));
        auditMark = audit.size();
    }

    public void commit() {
        trace("COMMIT");
        snapshot = null;
    }

    public void rollback() {
        trace("ROLLBACK");
        orders.clear();
        orders.putAll(snapshot);
        audit.subList(auditMark, audit.size()).clear();
        snapshot = null;
    }

    // ---------- efeitos externos ----------

    /** Estorna a cobrança do pedido no gateway; devolve o valor estornado. */
    public long refund(String orderId) {
        if (failingRefunds > 0) {
            failingRefunds--;
            trace("gateway: estorno de " + orderId + " → timeout");
            throw new GatewayDown(orderId);
        }
        long cents = charges.remove(orderId);
        refunds.put(orderId, cents);
        trace("gateway: estorno de " + brl(cents) + " para " + orderId);
        return cents;
    }

    public void email(String customer, String text) {
        trace("e-mail para " + customer + ": \"" + text + "\"");
        emails.add(customer + ": " + text);
    }

    public void failNextRefunds(int n) {
        failingRefunds = n;
    }

    // ---------- log e indicadores ----------

    public void trace(String line) {
        trace.add(line);
    }

    public List<String> takeTrace() {
        List<String> out = List.copyOf(trace);
        trace.clear();
        return out;
    }

    public boolean isCharged(String orderId) {
        return charges.containsKey(orderId);
    }

    public long refunded(String orderId) {
        return refunds.getOrDefault(orderId, 0L);
    }

    /** Dinheiro ainda cobrado de pedidos cancelados. */
    public long chargedForCancelled() {
        return orders.values().stream().filter(o -> o.status == Status.CANCELADO)
                .mapToLong(o -> charges.getOrDefault(o.id, 0L)).sum();
    }

    /** Unidades reservadas para pedidos cancelados: ninguém consegue vender. */
    public int stuckUnits() {
        return orders.values().stream().filter(o -> o.status == Status.CANCELADO).mapToInt(o -> o.reservedUnits).sum();
    }

    /** Pedidos que já tinham saído para entrega e foram cancelados. */
    public List<String> shippedButCancelled() {
        return orders.values().stream().filter(o -> o.shipped && o.status == Status.CANCELADO).map(o -> o.id).toList();
    }

    /** E-mails de "cancelado" para pedidos que não estão cancelados. */
    public List<String> lyingEmails() {
        return emails.stream().filter(e -> e.contains("cancelado")).filter(e -> orders.values().stream()
                .anyMatch(o -> e.contains(o.id) && o.status != Status.CANCELADO)).toList();
    }

    public List<String> emails() {
        return List.copyOf(emails);
    }

    public List<String> auditLog() {
        return List.copyOf(audit);
    }
}
