package designpatterns.architecture.acl.after;

import designpatterns.architecture.acl.after.Domain.CancelReason;
import designpatterns.architecture.acl.after.Domain.CancelResult;
import designpatterns.architecture.acl.after.Domain.Customer;
import designpatterns.architecture.acl.after.Domain.Line;
import designpatterns.architecture.acl.after.Domain.Order;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * O que o resto do sistema novo pede a "quem guarda pedidos", na língua do domínio.
 * Duas implementações: o ERP atrás do ACL e o sistema novo. O roteador escolhe entre elas.
 */
public interface OrderBackend {

    String name();

    Optional<Order> find(String id);

    Order create(Customer customer, List<Line> lines, LocalDate issuedOn);

    CancelResult cancel(String id, CancelReason reason);
}
