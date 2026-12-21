package designpatterns.idioms.result;

import java.util.HashMap;
import java.util.Map;

/**
 * O SDK do gateway de cartão, que não é nosso: devolve o id da transação ou lança CardDeclinedException.
 * O antifraude bloqueia o cartão depois de 3 recusas seguidas.
 */
public final class CardGateway {

    private final Map<String, Integer> declines = new HashMap<>();
    private int attempts;

    public String charge(String card, long cents) throws CardDeclinedException {
        attempts++;
        if (declines.getOrDefault(card, 0) >= 3) {
            throw new CardDeclinedException("cartão bloqueado pelo antifraude");
        }
        if (card.equals(Sample.POOR_CARD)) {
            declines.merge(card, 1, Integer::sum);
            throw new CardDeclinedException("saldo insuficiente");
        }
        return "TX-" + (8000 + attempts);
    }

    public int attempts() {
        return attempts;
    }

    public int declines(String card) {
        return declines.getOrDefault(card, 0);
    }

    public boolean blocked(String card) {
        return declines(card) >= 3;
    }
}
