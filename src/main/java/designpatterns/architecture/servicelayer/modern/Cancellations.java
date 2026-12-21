package designpatterns.architecture.servicelayer.modern;

import designpatterns.architecture.servicelayer.Actor;
import designpatterns.architecture.servicelayer.Shop;
import designpatterns.architecture.servicelayer.Shop.OrderRow;
import designpatterns.architecture.servicelayer.Status;

import static designpatterns.common.Console.brl;

import java.util.Optional;

/**
 * Moderno: as operações da aplicação como comandos (records), o resultado como tipo selado
 * e um handler com switch exaustivo. Nada de exceção para caminho esperado: recusa, permissão negada,
 * pedido inexistente e gateway fora do ar são valores que cada ponto de entrada traduz.
 */
public final class Cancellations {

    // ---------- comandos ----------

    public sealed interface Command permits CancelOrder, ExpireOrder { }

    /** Alguém (cliente, atendente, integração) pede o cancelamento. */
    public record CancelOrder(String orderId, String reason, Actor actor) implements Command {
        public CancelOrder {
            if (reason == null || reason.isBlank()) {
                throw new IllegalArgumentException("informe o motivo do cancelamento");
            }
        }
    }

    /** O job pede a expiração; o actor é sempre o sistema. */
    public record ExpireOrder(String orderId) implements Command { }

    // ---------- resultados ----------

    public sealed interface Outcome {
        String orderId();
    }

    public record Cancelled(String orderId, long refundedCents, int releasedUnits) implements Outcome { }

    public record Rejected(String orderId, String reason) implements Outcome { }

    public record Forbidden(String orderId, Actor actor) implements Outcome { }

    public record NotFound(String orderId) implements Outcome { }

    public record Unavailable(String orderId, String what) implements Outcome { }

    // ---------- domínio ----------

    /** O pedido como record: a regra diz por que não pode cancelar, ou nada se pode. */
    public record Order(String id, String customer, Status status, int hoursOld) {

        Optional<String> whyNotCancellable() {
            return switch (status) {
                case ENVIADO -> Optional.of(id + " já foi enviado: abra uma devolução");
                case CANCELADO -> Optional.of(id + " já está cancelado");
                case PAGO, AGUARDANDO_PAGAMENTO -> Optional.empty();
            };
        }

        Optional<String> whyNotExpired() {
            if (status != Status.AGUARDANDO_PAGAMENTO) {
                return Optional.of(id + " não está aguardando pagamento");
            }
            return hoursOld > 24 ? Optional.empty() : Optional.of(id + " tem " + hoursOld + " h, o prazo é 24 h");
        }

        boolean allows(Actor a) {
            return switch (a.role()) {
                case CLIENTE -> customer.equals(a.name());
                case ATENDENTE, SISTEMA -> true;
                case ESTAGIARIO -> false;
            };
        }
    }

    // ---------- handler ----------

    private final Shop shop;

    public Cancellations(Shop shop) {
        this.shop = shop;
    }

    public Outcome handle(Command command) {
        return switch (command) {
            case CancelOrder(var id, var reason, var actor) -> load(id)
                    .map(o -> !o.allows(actor) ? new Forbidden(id, actor)
                            : o.whyNotCancellable().<Outcome>map(why -> new Rejected(id, why))
                            .orElseGet(() -> cancel(o, reason, actor)))
                    .orElseGet(() -> new NotFound(id));
            case ExpireOrder(var id) -> load(id)
                    .map(o -> o.whyNotExpired().<Outcome>map(why -> new Rejected(id, why))
                            .orElseGet(() -> cancel(o, "sem pagamento em 24 h", Actor.SYSTEM)))
                    .orElseGet(() -> new NotFound(id));
        };
    }

    /** A transação e a sequência ficam aqui, uma vez só. */
    private Outcome cancel(Order o, String reason, Actor actor) {
        shop.begin();
        try {
            long refunded = o.status() == Status.PAGO ? shop.refund(o.id()) : 0;
            int units = shop.releaseReservation(o.id());
            shop.updateStatus(o.id(), Status.CANCELADO);
            shop.audit(o.id() + " cancelado por " + actor.name() + ": " + reason);
            shop.commit();
            shop.email(o.customer(), "Pedido " + o.id() + " cancelado" + (refunded > 0 ? ", estorno de " + brl(refunded) : ""));
            return new Cancelled(o.id(), refunded, units);
        } catch (Shop.GatewayDown e) {
            shop.rollback();
            return new Unavailable(o.id(), "gateway de pagamento");
        }
    }

    private Optional<Order> load(String id) {
        shop.trace("SELECT * FROM orders WHERE id = '" + id + "'");
        OrderRow r = shop.order(id);
        return Optional.ofNullable(r).map(x -> new Order(x.id, x.customer, x.status, x.hoursOld));
    }
}
