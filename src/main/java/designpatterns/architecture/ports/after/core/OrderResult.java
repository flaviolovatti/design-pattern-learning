package designpatterns.architecture.ports.after.core;

/**
 * O desfecho do checkout, na língua do negócio. Quem decide se isso vira 201, 409 ou uma linha
 * no relatório do CSV é o adaptador de entrada.
 */
public final class OrderResult {

    public enum Status { PLACED, OUT_OF_STOCK, DECLINED, PAYMENT_UNAVAILABLE }

    private final Status status;
    private final String orderId;   // só em PLACED
    private final long totalCents;
    private final String detail;    // o sku em falta, ou o motivo

    private OrderResult(Status status, String orderId, long totalCents, String detail) {
        this.status = status;
        this.orderId = orderId;
        this.totalCents = totalCents;
        this.detail = detail;
    }

    public static OrderResult placed(String orderId, long totalCents) {
        return new OrderResult(Status.PLACED, orderId, totalCents, null);
    }

    public static OrderResult outOfStock(String sku) {
        return new OrderResult(Status.OUT_OF_STOCK, null, 0, sku);
    }

    public static OrderResult declined(long totalCents) {
        return new OrderResult(Status.DECLINED, null, totalCents, null);
    }

    public static OrderResult unavailable(String reason) {
        return new OrderResult(Status.PAYMENT_UNAVAILABLE, null, 0, reason);
    }

    public Status status() {
        return status;
    }

    public String orderId() {
        return orderId;
    }

    public long totalCents() {
        return totalCents;
    }

    public String detail() {
        return detail;
    }
}
