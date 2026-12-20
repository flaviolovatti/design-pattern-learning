package designpatterns.behavioral.chainofresponsibility.after;

import designpatterns.behavioral.chainofresponsibility.RefundRequest;

import java.util.Optional;

/** O último elo do balcão: a loja física não devolve dinheiro acima da alçada, oferece vale-troca. */
public final class RegionalManager extends RefundHandler {

    @Override public String name() { return "gerente regional"; }

    @Override
    protected Optional<Decision> decide(RefundRequest r) {
        return Optional.of(Decision.approve(name(), "como vale-troca na loja, não em dinheiro"));
    }
}
