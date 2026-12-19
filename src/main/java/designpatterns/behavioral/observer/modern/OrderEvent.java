package designpatterns.behavioral.observer.modern;

/**
 * MODERNO: a família de eventos como tipo selado. O compilador conhece todos os eventos possíveis,
 * então um observador que trata "qualquer evento de pedido" com {@code switch} é verificado por exaustividade.
 */
public sealed interface OrderEvent {

    String orderId();

    record Paid(String orderId, String customer, long cents) implements OrderEvent { }

    record Shipped(String orderId, String trackingCode) implements OrderEvent { }

    record Cancelled(String orderId, String reason) implements OrderEvent { }
}
