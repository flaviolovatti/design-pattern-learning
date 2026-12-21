package designpatterns.architecture.acl.after;

import designpatterns.architecture.acl.after.Domain.CancelReason;
import designpatterns.architecture.acl.after.Domain.CancelResult;
import designpatterns.architecture.acl.after.Domain.Customer;
import designpatterns.architecture.acl.after.Domain.Line;
import designpatterns.architecture.acl.after.Domain.Order;
import designpatterns.architecture.acl.after.Domain.OrderStatus;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * O sistema novo de pedidos, com a sua própria base. A versão 1 ainda não sabe cancelar
 * pela loja; a versão 2 sabe. Os pedidos antigos chegam pela migração (Migration).
 */
public final class NewBackend implements OrderBackend {

    private final Map<String, Order> store = new LinkedHashMap<>();
    private final int version;
    private int seq = 1;
    private int calls;

    public NewBackend(int version) {
        this.version = version;
    }

    @Override
    public String name() {
        return "novo v" + version;
    }

    /** Carga vinda da migração ou da sincronização com o legado. */
    public void load(Order o) {
        store.put(o.id(), o);
    }

    public int size() {
        return store.size();
    }

    public int calls() {
        return calls;
    }

    @Override
    public Optional<Order> find(String id) {
        calls++;
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public Order create(Customer customer, List<Line> lines, LocalDate issuedOn) {
        calls++;
        Order o = new Order(String.format("N-%04d", seq++), customer, lines, OrderStatus.OPEN, issuedOn);
        store.put(o.id(), o);
        return o;
    }

    @Override
    public CancelResult cancel(String id, CancelReason reason) {
        calls++;
        Order o = store.get(id);
        if (o == null) {
            return new CancelResult(false, "pedido não encontrado");
        }
        if (version == 1 && reason == CancelReason.STORE) {
            return new CancelResult(false, "cancelamento pela loja não implementado");
        }
        if (!o.status().active()) {
            return new CancelResult(false, "já estava cancelado");
        }
        if (!o.status().cancellable()) {
            return new CancelResult(false, "já saiu para entrega");
        }
        store.put(id, o.withStatus(reason == CancelReason.STORE ? OrderStatus.CANCELLED_BY_STORE : OrderStatus.CANCELLED_BY_CUSTOMER));
        return new CancelResult(true, "cancelado");
    }
}
