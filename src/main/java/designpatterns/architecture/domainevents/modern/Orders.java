package designpatterns.architecture.domainevents.modern;

import designpatterns.architecture.domainevents.Sample;
import designpatterns.architecture.domainevents.Store;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Moderno: eventos como records selados, o agregado imutável que devolve o estado novo junto com
 * os fatos, e um barramento tipado. Inclui o limite do desenho: um processo que cai entre o commit
 * e a publicação perde o evento, que só existia em memória.
 */
public final class Orders {

    private Orders() {
    }

    public enum Status { PENDENTE, PAGO, CANCELADO }

    public sealed interface OrderEvent permits OrderPaid, OrderCancelled {
        String orderId();
    }

    public record OrderPaid(String orderId, String customer, long totalCents, String channel) implements OrderEvent { }

    public record OrderCancelled(String orderId, long totalCents, boolean wasPaid) implements OrderEvent { }

    /** O resultado de uma decisão do agregado: o estado novo e o que aconteceu. */
    public record Decision(Order order, List<OrderEvent> events) {
        public Decision {
            events = List.copyOf(events);
        }
    }

    public record Order(String id, String customer, long totalCents, Status status) {

        public Decision pay(String channel) {
            if (status != Status.PENDENTE) {
                throw new IllegalStateException(id + " já está " + status);
            }
            return new Decision(new Order(id, customer, totalCents, Status.PAGO),
                    List.of(new OrderPaid(id, customer, totalCents, channel)));
        }

        public Decision cancel() {
            if (status == Status.CANCELADO) {
                throw new IllegalStateException(id + " já está cancelado");
            }
            return new Decision(new Order(id, customer, totalCents, Status.CANCELADO),
                    List.of(new OrderCancelled(id, totalCents, status == Status.PAGO)));
        }
    }

    /** Assinaturas por tipo de evento; o tipo do handler é o tipo do evento. */
    public static final class Bus {
        private final Map<Class<? extends OrderEvent>, List<Consumer<OrderEvent>>> subs = new LinkedHashMap<>();

        public <E extends OrderEvent> Bus on(Class<E> type, Consumer<? super E> handler) {
            subs.computeIfAbsent(type, t -> new ArrayList<>()).add(e -> handler.accept(type.cast(e)));
            return this;
        }

        public List<String> publish(List<OrderEvent> events) {
            List<String> failures = new ArrayList<>();
            for (OrderEvent e : events) {
                for (Consumer<OrderEvent> h : subs.getOrDefault(e.getClass(), List.of())) {
                    try {
                        h.accept(e);
                    } catch (RuntimeException ex) {
                        failures.add(e.orderId() + ": " + ex.getMessage());
                    }
                }
            }
            return failures;
        }
    }

    /** Uma linha da linha do tempo do pedido: o switch é exaustivo, e um evento novo não compila sem um caso. */
    public static String timeline(OrderEvent e) {
        return switch (e) {
            case OrderPaid p -> p.orderId() + " pago pelo " + p.channel() + ": " + designpatterns.common.Console.brl(p.totalCents());
            case OrderCancelled c when c.wasPaid() -> c.orderId() + " cancelado: estornar " + designpatterns.common.Console.brl(c.totalCents());
            case OrderCancelled c -> c.orderId() + " cancelado antes do pagamento";
        };
    }

    /** O barramento da loja: os mesmos efeitos do clássico, mais o que fazer quando um pedido pago é cancelado. */
    public static Bus bus(Store s, List<String> timeline) {
        return new Bus()
                .on(OrderPaid.class, p -> s.mailer.send(p.orderId(), p.customer(), "Pedido " + p.orderId() + " pago!"))
                .on(OrderPaid.class, p -> s.loyalty.credit(p.orderId(), p.totalCents() / 100))
                .on(OrderPaid.class, p -> s.warehouse.pick(p.orderId()))
                .on(OrderPaid.class, p -> s.invoices.issue(p.orderId(), p.totalCents()))
                .on(OrderPaid.class, p -> timeline.add(timeline(p)))
                .on(OrderCancelled.class, c -> {
                    if (c.wasPaid()) {
                        s.loyalty.debit(c.orderId(), c.totalCents() / 100);
                        s.warehouse.cancel(c.orderId());
                    }
                })
                .on(OrderCancelled.class, c -> timeline.add(timeline(c)));
    }

    /** O caso de uso: decide, grava, confirma e publica. {@code crashAfterCommit} simula o processo morrendo no meio. */
    public static final class PayAndPublish {
        private final Store s;
        private final Bus bus;

        public PayAndPublish(Store s, Bus bus) {
            this.s = s;
            this.bus = bus;
        }

        public String pay(String id, String channel, boolean crashAfterCommit) {
            return apply(id, o -> o.pay(channel), crashAfterCommit);
        }

        public String cancel(String id) {
            return apply(id, Order::cancel, false);
        }

        private String apply(String id, java.util.function.Function<Order, Decision> decide, boolean crashAfterCommit) {
            Sample.OrderData data = Sample.order(id);
            Order current = new Order(id, data.customer(), data.totalCents(), Status.valueOf(s.db.status(id)));
            Decision d = decide.apply(current);
            s.db.begin();
            s.db.update(id, d.order().status().name());
            s.db.commit();
            if (crashAfterCommit) {
                return "💥 processo caiu depois do commit: " + d.events().size() + " evento(s) perdido(s)";
            }
            List<String> failures = bus.publish(d.events());
            return d.order().status().name().toLowerCase() + (failures.isEmpty() ? "" : ", a refazer: " + failures);
        }
    }
}
