package designpatterns.behavioral.chainofresponsibility.after;

import designpatterns.behavioral.chainofresponsibility.RefundRequest;

import java.util.Optional;

/** Recusa contas marcadas e quem pediu 3 ou mais reembolsos em 30 dias. Não aprova nada: ou recusa, ou passa. */
public final class FraudGuard extends RefundHandler {

    static final int MAX_REFUNDS_30D = 3;

    @Override public String name() { return "antifraude"; }

    @Override
    protected Optional<Decision> decide(RefundRequest r) {
        if (r.flagged()) return Optional.of(Decision.reject(name(), "conta marcada pelo antifraude"));
        if (r.refundsLast30d() >= MAX_REFUNDS_30D) return Optional.of(Decision.reject(name(), r.refundsLast30d() + " reembolsos em 30 dias"));
        return Optional.empty();
    }
}
