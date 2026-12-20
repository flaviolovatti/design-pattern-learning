package designpatterns.behavioral.interpreter.after;

import designpatterns.behavioral.interpreter.Cart;

/**
 * Uma promoção salva: a regra é analisada uma vez, quando o marketing clica em salvar.
 * Se tem erro, a promoção nem é criada; se foi criada, interpretar não lança exceção.
 */
public final class Promotion {

    private final String name;
    private final Condition condition;

    private Promotion(String name, Condition condition) {
        this.name = name;
        this.condition = condition;
    }

    public static Promotion define(String name, String source) {
        return new Promotion(name, RuleParser.parse(source));
    }

    public String name() {
        return name;
    }

    public Condition condition() {
        return condition;
    }

    public boolean appliesTo(Cart cart) {
        return condition.interpret(cart);
    }
}
