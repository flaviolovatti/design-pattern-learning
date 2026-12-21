package designpatterns.principles.ocp;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * A suíte antiga: os cinco pedidos com as campanhas de sempre. Roda contra qualquer desenho,
 * recebendo só a função "carrinho → cotação".
 */
public final class OldTests {

    private OldTests() {
    }

    public record Result(String cartId, long expected, long actual) {
        public boolean ok() {
            return expected == actual;
        }
    }

    public static List<Result> run(Function<Cart, Quote> pricing) {
        List<Result> out = new ArrayList<>();
        for (Cart c : Sample.carts()) {
            out.add(new Result(c.id(), Sample.EXPECTED_V1.get(c.id()), pricing.apply(c).total()));
        }
        return out;
    }

    public static long passed(List<Result> results) {
        return results.stream().filter(Result::ok).count();
    }
}
