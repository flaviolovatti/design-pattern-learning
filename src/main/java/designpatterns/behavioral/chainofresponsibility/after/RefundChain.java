package designpatterns.behavioral.chainofresponsibility.after;

import designpatterns.behavioral.chainofresponsibility.RefundRequest;

import java.util.ArrayList;
import java.util.List;

/**
 * Monta a corrente e é a única porta de entrada para quem pede reembolso.
 *
 * <p>A ordem que pode variar (quais alçadas, com que limites) fica em quem monta a corrente.
 * A ordem que não pode variar (antifraude primeiro) fica em {@link #guarded}: não depende de alguém lembrar.
 */
public final class RefundChain {

    /** O resultado e o caminho que o pedido percorreu até ser decidido. */
    public record Result(Decision decision, List<String> path) {
        public Result {
            path = List.copyOf(path);
        }
    }

    private final RefundHandler head;

    private RefundChain(RefundHandler head) {
        this.head = head;
    }

    /** Liga os elos na ordem dada. Sem garantia nenhuma: é aqui que o bug do "antes" pode voltar. */
    public static RefundChain of(RefundHandler... handlers) {
        for (int i = 0; i < handlers.length - 1; i++) handlers[i].setNext(handlers[i + 1]);
        return new RefundChain(handlers[0]);
    }

    /** Liga os elos na ordem dada, sempre com um {@link FraudGuard} novo na frente. */
    public static RefundChain guarded(RefundHandler... handlers) {
        RefundHandler[] all = new RefundHandler[handlers.length + 1];
        all[0] = new FraudGuard();
        System.arraycopy(handlers, 0, all, 1, handlers.length);
        return of(all);
    }

    public Result process(RefundRequest r) {
        List<String> path = new ArrayList<>();
        Decision d = head.handle(r, path);
        return new Result(d, path);
    }
}
