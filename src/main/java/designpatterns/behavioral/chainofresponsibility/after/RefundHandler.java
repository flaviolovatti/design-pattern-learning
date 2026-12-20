package designpatterns.behavioral.chainofresponsibility.after;

import designpatterns.behavioral.chainofresponsibility.RefundRequest;

import java.util.List;
import java.util.Optional;

/**
 * DEPOIS: um elo da corrente. Cada elo decide o pedido ou o passa para o próximo, sem saber quem é o próximo
 * nem quantos elos existem.
 *
 * <p>{@link #handle} é um Template Method (o 17): o encadeamento é escrito uma vez, aqui, e é {@code final}.
 * As subclasses só respondem "decido ou não" em {@link #decide}. Nenhum elo consegue esquecer de chamar o próximo.
 *
 * <p>O {@code next} mutável é o desenho clássico do GoF, e tem uma armadilha: a mesma instância em duas
 * correntes tem um {@code next} só. O cenário 3 da demo mostra o estrago; o pacote {@code modern} evita.
 */
public abstract class RefundHandler {

    private RefundHandler next;

    /** Liga este elo ao próximo. Chamado por {@link RefundChain}, não por quem usa a corrente. */
    void setNext(RefundHandler next) {
        this.next = next;
    }

    /** Percorre a corrente a partir deste elo, anotando em {@code path} por onde o pedido passou. */
    public final Decision handle(RefundRequest r, List<String> path) {
        path.add(name());
        Optional<Decision> d = decide(r);
        if (d.isPresent()) return d.get();
        if (next == null) return new Decision(Decision.Kind.SEM_DECISAO, "fim da corrente", "o pedido chegou ao fim da corrente sem decisão");
        return next.handle(r, path);
    }

    /** O nome do elo, para o histórico. */
    public abstract String name();

    /** Decide o pedido, ou devolve vazio para passá-lo adiante. */
    protected abstract Optional<Decision> decide(RefundRequest r);
}
