package designpatterns.behavioral.interpreter.before;

import designpatterns.behavioral.interpreter.Cart;
import designpatterns.behavioral.interpreter.Promotions.Rule;

import java.util.ArrayList;
import java.util.List;

/**
 * Aplica as regras no checkout. Uma regra que estoura vira "não se aplica", para não derrubar a compra,
 * e o erro vai para um log que ninguém lê.
 */
public final class PromotionEngine {

    private final RuleEvaluator evaluator = new RuleEvaluator();
    private final List<String> log = new ArrayList<>();

    public boolean applies(Rule rule, Cart cart) {
        try {
            return evaluator.matches(rule.source(), cart);
        } catch (RuntimeException e) {
            log.add(rule.name() + " / " + cart.customer() + ": " + e.getClass().getSimpleName() + " " + e.getMessage());
            return false;
        }
    }

    public List<String> log() {
        return log;
    }
}
