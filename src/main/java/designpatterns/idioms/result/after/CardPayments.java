package designpatterns.idioms.result.after;

import designpatterns.idioms.result.CardDeclinedException;
import designpatterns.idioms.result.CardGateway;

/**
 * A borda com o SDK: a exceção checada de recusa vira um Result aqui, num lugar só.
 * InfraException (timeout, gateway fora) não é capturada: continua sendo exceção.
 */
public final class CardPayments {

    private final CardGateway gateway;
    private int converted;

    public CardPayments(CardGateway gateway) {
        this.gateway = gateway;
    }

    public Result<String, CheckoutError> charge(String card, long cents) {
        try {
            return Result.success(gateway.charge(card, cents));
        } catch (CardDeclinedException e) {
            converted++;
            return Result.failure(CheckoutError.declined(e.reason()));
        }
    }

    /** Quantas exceções do SDK foram convertidas em Result. */
    public int converted() {
        return converted;
    }
}
