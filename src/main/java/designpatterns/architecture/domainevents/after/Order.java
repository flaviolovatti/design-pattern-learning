package designpatterns.architecture.domainevents.after;

import java.util.ArrayList;
import java.util.List;

/**
 * O agregado. Valida a mudança, muda o próprio estado e registra o fato numa lista interna.
 * Não conhece e-mail, fidelidade, CD nem nota fiscal.
 */
public final class Order {

    private final String id;
    private final String customer;
    private final long totalCents;
    private String status;
    private final List<DomainEvent> events = new ArrayList<>();

    public Order(String id, String customer, long totalCents, String status) {
        this.id = id;
        this.customer = customer;
        this.totalCents = totalCents;
        this.status = status;
    }

    public void pay(String channel) {
        if (!status.equals("PENDENTE")) {
            throw new IllegalStateException(id + " já está " + status);
        }
        status = "PAGO";
        events.add(new OrderPaid(id, customer, totalCents, channel));
    }

    public void cancel() {
        if (status.equals("CANCELADO")) {
            throw new IllegalStateException(id + " já está cancelado");
        }
        boolean wasPaid = status.equals("PAGO");
        status = "CANCELADO";
        events.add(new OrderCancelled(id, totalCents, wasPaid));
    }

    /** Entrega os eventos registrados e esvazia a lista: cada fato é publicado uma vez. */
    public List<DomainEvent> pullEvents() {
        List<DomainEvent> out = List.copyOf(events);
        events.clear();
        return out;
    }

    public String id() { return id; }
    public String status() { return status; }
}
