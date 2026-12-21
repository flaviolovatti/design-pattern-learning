package designpatterns.principles.ocp;

import java.util.List;

/** O resultado do motor de descontos para um carrinho, igual nos três desenhos. */
public record Quote(String cartId, long subtotal, long discount, long shipping, long total, List<String> lines) {

    public Quote {
        lines = List.copyOf(lines);
    }
}
