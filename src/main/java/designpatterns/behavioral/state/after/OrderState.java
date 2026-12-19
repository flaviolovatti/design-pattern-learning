package designpatterns.behavioral.state.after;

/**
 * DEPOIS: cada estado é uma classe. Todas as transições existem na interface, e o padrão é recusar.
 * Cada estado sobrescreve só o que ele permite. "O que o estado PAGO aceita" está num arquivo só.
 *
 * <p>Cada transição devolve o próximo estado. O contexto ({@link Order}) só troca a referência.
 */
public interface OrderState {

    String name();

    default OrderState pay(Order o, String paymentId) { throw refuse("pagar"); }

    default OrderState ship(Order o, String trackingCode) { throw refuse("enviar"); }

    default OrderState deliver(Order o) { throw refuse("entregar"); }

    default OrderState cancel(Order o, String reason) { throw refuse("cancelar"); }

    /** Pedido de devolução depois de entregue. Um requisito novo que só um estado implementa. */
    default OrderState requestReturn(Order o, String reason) { throw refuse("devolver"); }

    private IllegalStateException refuse(String action) {
        return new IllegalStateException("não dá para " + action + " um pedido " + name());
    }
}
