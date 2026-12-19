package designpatterns.behavioral.state.modern;

/**
 * MODERNO: estados e eventos como tipos selados, e a máquina inteira numa função pura.
 *
 * <p>A diferença para o {@code after}: lá, cada estado tem comportamento (métodos).
 * Aqui, os estados são só dados e a tabela de transição fica num {@code switch} único,
 * com padrões de record. Ganha-se uma visão da máquina inteira num lugar só e
 * estados imutáveis, fáceis de gravar em banco. Perde-se o "um arquivo por estado"
 * quando cada estado tem muita lógica.
 */
public sealed interface OrderStatus {

    record Created() implements OrderStatus { }

    record Paid(String paymentId) implements OrderStatus { }

    record Shipped(String paymentId, String trackingCode) implements OrderStatus { }

    record Delivered(String paymentId) implements OrderStatus { }

    record Cancelled(String reason, boolean refunded) implements OrderStatus { }

    sealed interface Event {
        record Pay(String paymentId) implements Event { }
        record Ship(String trackingCode) implements Event { }
        record Deliver() implements Event { }
        record Cancel(String reason) implements Event { }
    }

    /** O par (estado atual, evento): é sobre ele que o switch faz o pattern matching. */
    record Transition(OrderStatus from, Event event) { }

    static OrderStatus next(OrderStatus from, Event event) {
        return switch (new Transition(from, event)) {
            case Transition(Created c, Event.Pay(String id)) -> new Paid(id);
            case Transition(Created c, Event.Cancel(String why)) -> new Cancelled(why, false);
            case Transition(Paid(String id), Event.Ship(String code)) -> new Shipped(id, code);
            case Transition(Paid p, Event.Cancel(String why)) -> new Cancelled(why, true);
            case Transition(Shipped(String id, String code), Event.Deliver d) -> new Delivered(id);
            case Transition t -> throw new IllegalStateException(
                    "transição inválida: " + t.from().getClass().getSimpleName() + " + " + t.event().getClass().getSimpleName());
        };
    }

    /** Uma pergunta que cruza todos os estados. Exaustivo: um estado novo quebra a compilação aqui. */
    static String customerMessage(OrderStatus s) {
        return switch (s) {
            case Created c -> "Aguardando pagamento";
            case Paid p -> "Pagamento aprovado, preparando envio";
            case Shipped(String id, String code) -> "A caminho! Rastreio: " + code;
            case Delivered d -> "Entregue";
            case Cancelled(String why, boolean refunded) -> "Cancelado (" + why + ")" + (refunded ? ", estorno em até 7 dias" : "");
        };
    }
}
