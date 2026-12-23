package designpatterns.architecture.acl.after;

import designpatterns.architecture.acl.LegacyErp;
import designpatterns.architecture.acl.after.Domain.CancelReason;
import designpatterns.architecture.acl.after.Domain.CancelResult;
import designpatterns.architecture.acl.after.Domain.Customer;
import designpatterns.architecture.acl.after.Domain.Line;
import designpatterns.architecture.acl.after.Domain.Listing;
import designpatterns.architecture.acl.after.Domain.Order;
import designpatterns.architecture.acl.after.ErpTranslator.ErpTranslationException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A fachada do ACL: implementa a interface do domínio chamando o ERP e traduzindo
 * ida e volta. É o Adapter + Facade + Translator que Evans chama de camada anticorrupção.
 */
public final class LegacyBackend implements OrderBackend {

    private final LegacyErp erp;
    private final ErpTranslator t = new ErpTranslator();

    public LegacyBackend(LegacyErp erp) {
        this.erp = erp;
    }

    @Override
    public Optional<Order> find(String id) {
        Map<String, String> r = erp.consulta(id);
        return r == null ? Optional.empty() : Optional.of(t.toDomain(r));
    }

    /** Um registro que não traduz fica de fora, com o motivo, em vez de parar a leitura dos outros. */
    @Override
    public Listing all() {
        List<Order> orders = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        for (Map<String, String> r : erp.todos()) {
            try {
                orders.add(t.toDomain(r));
            } catch (ErpTranslationException e) {
                skipped.add(e.getMessage());
            }
        }
        return new Listing(orders, skipped);
    }

    @Override
    public Order create(Customer customer, List<Line> lines, LocalDate issuedOn) {
        String numped = erp.inclui(t.toErpCustomer(customer), t.toErpItems(lines), t.toErpDate(issuedOn));
        return find(numped).orElseThrow();
    }

    @Override
    public CancelResult cancel(String id, CancelReason reason) {
        String answer = erp.cancela(id, t.toErpOrigin(reason));
        return new CancelResult(answer.equals("OK"), t.cancelMessage(answer));
    }
}
