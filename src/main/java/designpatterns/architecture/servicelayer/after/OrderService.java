package designpatterns.architecture.servicelayer.after;

import static designpatterns.common.Console.brl;

import designpatterns.architecture.servicelayer.Actor;

import java.util.List;

/**
 * O Service Layer: as operações que a aplicação oferece, cada uma com a sua transação e a sua checagem de permissão.
 * O serviço coordena (carrega, autoriza, pede ao pedido que se cancele, estorna, libera, audita, avisa),
 * mas não decide regra de negócio: "enviado não cancela" está em Order.cancel().
 */
public final class OrderService {

    /** O que um cancelamento produziu, para cada ponto de entrada mostrar do seu jeito. */
    public record CancelReceipt(String orderId, String customer, long refundedCents, int releasedUnits) { }

    public static final class NotFound extends RuntimeException {
        @java.io.Serial
        private static final long serialVersionUID = 1L;

        public NotFound(String id) {
            super(id + " não existe");
        }
    }

    public static final class NotAllowed extends RuntimeException {
        @java.io.Serial
        private static final long serialVersionUID = 1L;

        public NotAllowed(Actor actor, String id) {
            super(actor + " não pode cancelar " + id);
        }
    }

    private final Ports.OrderRepository orders;
    private final Ports.Payments payments;
    private final Ports.Inventory inventory;
    private final Ports.Notifier notifier;
    private final Ports.AuditLog audit;
    private final Ports.Transactions tx;

    public OrderService(Ports.OrderRepository orders, Ports.Payments payments, Ports.Inventory inventory,
                        Ports.Notifier notifier, Ports.AuditLog audit, Ports.Transactions tx) {
        this.orders = orders;
        this.payments = payments;
        this.inventory = inventory;
        this.notifier = notifier;
        this.audit = audit;
        this.tx = tx;
    }

    public CancelReceipt cancel(String orderId, String reason, Actor actor) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("informe o motivo do cancelamento");
        }
        CancelReceipt receipt = tx.inTransaction(() -> {
            Order order = orders.findById(orderId).orElseThrow(() -> new NotFound(orderId));
            authorize(actor, order);
            boolean paid = order.isPaid();
            order.cancel();                                         // a regra: no domínio
            long refunded = paid ? payments.refund(order.id()) : 0; // se falhar, rollback
            int units = order.takeReservation();
            inventory.release(order.id(), order.sku(), units);
            orders.save(order);
            audit.record(orderId + " cancelado por " + actor.name() + ": " + reason);
            return new CancelReceipt(orderId, order.customer(), refunded, units);
        });
        // depois do commit: o e-mail nunca conta algo que o banco desfez
        notifier.send(receipt.customer(), "Pedido " + orderId + " cancelado"
                + (receipt.refundedCents() > 0 ? ", estorno de " + brl(receipt.refundedCents()) : ""));
        return receipt;
    }

    /** Ids dos pedidos sem pagamento há mais de maxHours: o job pergunta ao serviço, não ao banco. */
    public List<String> expiredUnpaid(int maxHours) {
        return orders.all().stream().filter(o -> o.isExpired(maxHours)).map(Order::id).toList();
    }

    private static void authorize(Actor actor, Order order) {
        boolean ok = switch (actor.role()) {
            case CLIENTE -> order.customer().equals(actor.name());
            case ATENDENTE, SISTEMA -> true;
            case ESTAGIARIO -> false;
        };
        if (!ok) {
            throw new NotAllowed(actor, order.id());
        }
    }
}
