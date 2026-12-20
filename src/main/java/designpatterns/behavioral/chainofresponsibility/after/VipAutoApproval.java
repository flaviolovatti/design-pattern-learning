package designpatterns.behavioral.chainofresponsibility.after;

import designpatterns.behavioral.chainofresponsibility.RefundRequest;

import java.util.Optional;

/** A regra nova: cliente VIP tem reembolso automático até R$ 1.000,00. Um arquivo novo, nenhum alterado. */
public final class VipAutoApproval extends RefundHandler {

    static final long LIMIT_CENTS = 100_000;

    @Override public String name() { return "VIP automático"; }

    @Override
    protected Optional<Decision> decide(RefundRequest r) {
        return r.tier() == RefundRequest.Tier.VIP && r.amountCents() <= LIMIT_CENTS
                ? Optional.of(Decision.approve(name(), "cliente VIP até R$ 1.000,00"))
                : Optional.empty();
    }
}
