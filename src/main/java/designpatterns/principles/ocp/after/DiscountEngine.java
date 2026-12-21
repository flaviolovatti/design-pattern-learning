package designpatterns.principles.ocp.after;

import designpatterns.principles.ocp.Cart;
import designpatterns.principles.ocp.Quote;
import designpatterns.principles.ocp.after.DiscountRule.Adjustment;
import designpatterns.principles.ocp.after.DiscountRule.Context;
import designpatterns.principles.ocp.after.DiscountRule.Stage;

import java.util.ArrayList;
import java.util.List;

/**
 * Fechado para modificação: aplica as regras por estágio, na ordem em que foram registradas.
 * A política de acumulação está escrita aqui, num lugar só: todas acumulam, cada uma sobre o que sobrou.
 */
public final class DiscountEngine {

    private final List<DiscountRule> rules;

    public DiscountEngine(List<DiscountRule> rules) {
        this.rules = List.copyOf(rules);
    }

    public Quote quote(Cart cart) {
        long running = cart.subtotal();
        long shipping = cart.shippingCents();
        List<String> lines = new ArrayList<>();
        for (Stage stage : Stage.values()) {
            for (DiscountRule rule : rules) {
                if (rule.stage() != stage) {
                    continue;
                }
                Adjustment a = rule.apply(new Context(cart, running, shipping));
                if (!a.isNone()) {
                    running -= a.orderOff();
                    shipping -= a.shippingOff();
                    lines.add(a.line());
                }
            }
        }
        long subtotal = cart.subtotal();
        return new Quote(cart.id(), subtotal, subtotal - running, shipping, running + shipping, lines);
    }

    public List<DiscountRule> rules() {
        return rules;
    }
}
