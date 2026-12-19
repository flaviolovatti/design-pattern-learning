package designpatterns.behavioral.state.after;

/**
 * Os estados concretos. Estados sem dados podem ser singletons (enum de um valor ou constante).
 * Estados com dados ({@link Shipped}) carregam só o que faz sentido para eles.
 */
public final class States {

    private States() {
    }

    public static final OrderState NEW = new OrderState() {
        public String name() { return "NOVO"; }

        public OrderState pay(Order o, String paymentId) {
            o.effect("pagamento " + paymentId + " capturado");
            return new Paid(paymentId);
        }

        public OrderState cancel(Order o, String reason) {
            o.effect("cancelado: " + reason + " (nada a estornar)");
            return CANCELLED;
        }
    };

    public record Paid(String paymentId) implements OrderState {
        public String name() { return "PAGO"; }

        public OrderState ship(Order o, String trackingCode) {
            o.effect("etiqueta " + trackingCode + " gerada");
            return new Shipped(paymentId, trackingCode);
        }

        public OrderState cancel(Order o, String reason) {
            o.effect("estorno de " + paymentId);
            o.effect("cancelado: " + reason);
            return CANCELLED;
        }
    }

    /** Enviado não sobrescreve cancel(): a recusa vem do default. O bug do "antes" não tem como acontecer. */
    public record Shipped(String paymentId, String trackingCode) implements OrderState {
        public String name() { return "ENVIADO"; }

        public OrderState deliver(Order o) {
            o.effect("entrega confirmada (" + trackingCode + ")");
            return new Delivered(paymentId);
        }
    }

    public record Delivered(String paymentId) implements OrderState {
        public String name() { return "ENTREGUE"; }

        public OrderState requestReturn(Order o, String reason) {
            o.effect("coleta de devolução agendada: " + reason);
            return new Returning(paymentId);
        }
    }

    /** Estado novo para o requisito de devolução: um arquivo (aqui, um record) novo e uma linha em Delivered. */
    public record Returning(String paymentId) implements OrderState {
        public String name() { return "EM_DEVOLUCAO"; }

        public OrderState deliver(Order o) {   // o produto voltou ao centro de distribuição
            o.effect("produto recebido de volta; estorno de " + paymentId);
            return CANCELLED;
        }
    }

    public static final OrderState CANCELLED = () -> "CANCELADO";
}
