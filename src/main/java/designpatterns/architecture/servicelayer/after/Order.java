package designpatterns.architecture.servicelayer.after;

import designpatterns.architecture.servicelayer.Status;

/**
 * O agregado: as regras de cancelamento moram aqui, não no serviço.
 * O Service Layer coordena; quem decide se um pedido pode ser cancelado é o pedido.
 */
public final class Order {

    private final String id;
    private final String customer;
    private final String sku;
    private final long totalCents;
    private final int hoursOld;
    private Status status;
    private int reservedUnits;

    public Order(String id, String customer, String sku, long totalCents, int hoursOld, Status status, int reservedUnits) {
        this.id = id;
        this.customer = customer;
        this.sku = sku;
        this.totalCents = totalCents;
        this.hoursOld = hoursOld;
        this.status = status;
        this.reservedUnits = reservedUnits;
    }

    public void cancel() {
        switch (status) {
            case ENVIADO -> throw new IllegalStateException(id + " já foi enviado: abra uma devolução");
            case CANCELADO -> throw new IllegalStateException(id + " já está cancelado");
            default -> status = Status.CANCELADO;
        }
    }

    /** Pago = há dinheiro a devolver se cancelar. */
    public boolean isPaid() {
        return status == Status.PAGO;
    }

    public boolean isExpired(int maxHoursUnpaid) {
        return status == Status.AGUARDANDO_PAGAMENTO && hoursOld > maxHoursUnpaid;
    }

    /** Entrega a reserva para ser devolvida ao estoque e zera a do pedido. */
    public int takeReservation() {
        int n = reservedUnits;
        reservedUnits = 0;
        return n;
    }

    public String id() { return id; }
    public String customer() { return customer; }
    public String sku() { return sku; }
    public long totalCents() { return totalCents; }
    public int hoursOld() { return hoursOld; }
    public Status status() { return status; }
    public int reservedUnits() { return reservedUnits; }
}
