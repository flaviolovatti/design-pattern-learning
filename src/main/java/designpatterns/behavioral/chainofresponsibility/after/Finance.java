package designpatterns.behavioral.chainofresponsibility.after;

import designpatterns.behavioral.chainofresponsibility.RefundRequest;

import java.util.Optional;

/** O último elo do app: decide sempre. Aprova com nota fiscal, recusa sem. */
public final class Finance extends RefundHandler {

    @Override public String name() { return "financeiro"; }

    @Override
    protected Optional<Decision> decide(RefundRequest r) {
        return Optional.of(r.hasInvoice()
                ? Decision.approve(name(), "com nota fiscal")
                : Decision.reject(name(), "acima de R$ 2.000,00 sem nota fiscal"));
    }
}
