package designpatterns.idioms.nullobject.before;

import designpatterns.idioms.nullobject.before.Model.Customer;
import designpatterns.idioms.nullobject.before.Model.Store;

import java.util.ArrayList;
import java.util.List;

/**
 * O e-mail mensal da fidelidade. Usa o find "leve" para não pesar no banco, e lê o null da
 * fidelidade como "não participa", quando ali ele quer dizer "não carregado".
 */
public final class LoyaltyEmailJob {

    /** Checagens de null nesta classe. */
    public static final int NULL_CHECKS = 1;

    private final Store store;

    public LoyaltyEmailJob(Store store) {
        this.store = store;
    }

    public List<String> run(List<String> customerIds) {
        List<String> out = new ArrayList<>();
        for (String id : customerIds) {
            Customer c = store.findCustomerLight(id);
            if (c.loyalty() == null) {
                out.add(id + ": convite — \"você ainda não participa da fidelidade\"");
            } else {
                out.add(id + ": saldo — \"você tem " + c.loyalty().points() + " pontos\"");
            }
        }
        return out;
    }
}
