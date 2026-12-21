package designpatterns.principles.ocp.after;

import designpatterns.principles.ocp.Cart;

/**
 * O ponto de extensão: uma campanha é uma classe que diz em que estágio entra,
 * quanto desconta e qual é o seu banner. O motor não conhece nenhuma delas pelo nome.
 */
public interface DiscountRule {

    /** Itens primeiro, depois o pedido, por último o frete: cada estágio vê o que os anteriores deixaram. */
    enum Stage { ITEM, ORDER, SHIPPING }

    /** O que a regra enxerga: o carrinho, o subtotal já com os descontos anteriores e o frete atual. */
    record Context(Cart cart, long running, long shipping) { }

    /** Quanto a regra tira do pedido e do frete. */
    record Adjustment(long orderOff, long shippingOff, String line) {
        public static final Adjustment NONE = new Adjustment(0, 0, "");

        public boolean isNone() {
            return orderOff == 0 && shippingOff == 0;
        }
    }

    Stage stage();

    Adjustment apply(Context ctx);

    /** Obrigatório: uma campanha nova não compila sem o texto do banner. */
    String banner();

    /** Rótulo do relatório; por padrão, o nome da classe. */
    default String reportLabel() {
        return getClass().getSimpleName();
    }
}
