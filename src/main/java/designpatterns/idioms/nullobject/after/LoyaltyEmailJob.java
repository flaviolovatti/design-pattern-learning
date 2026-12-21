package designpatterns.idioms.nullobject.after;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** O e-mail da fidelidade. Quem decide como carregar o cliente é quem monta o job. */
public final class LoyaltyEmailJob {

    /** Checagens de null nesta classe. */
    public static final int NULL_CHECKS = 0;

    private final Function<String, Customer> loader;

    public LoyaltyEmailJob(Function<String, Customer> loader) {
        this.loader = loader;
    }

    public List<String> run(List<String> customerIds) {
        List<String> out = new ArrayList<>();
        for (String id : customerIds) {
            Customer c = loader.apply(id);
            out.add(c.loyalty().member()
                    ? id + ": saldo — \"você tem " + c.loyalty().points() + " pontos\""
                    : id + ": convite — \"você ainda não participa da fidelidade\"");
        }
        return out;
    }
}
