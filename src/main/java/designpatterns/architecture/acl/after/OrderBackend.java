package designpatterns.architecture.acl.after;

import designpatterns.architecture.acl.after.Domain.CancelReason;
import designpatterns.architecture.acl.after.Domain.CancelResult;
import designpatterns.architecture.acl.after.Domain.Customer;
import designpatterns.architecture.acl.after.Domain.Line;
import designpatterns.architecture.acl.after.Domain.Listing;
import designpatterns.architecture.acl.after.Domain.Order;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * O que o resto do sistema novo pede a "quem guarda pedidos", na língua do domínio.
 * A implementação de hoje é o ERP atrás do ACL ({@link LegacyBackend}). Um dia trocar o ERP
 * é escrever outra implementação; a troca em si é o Strangler Fig, no software-architecture-learning (05).
 */
public interface OrderBackend {

    Optional<Order> find(String id);

    Listing all();

    Order create(Customer customer, List<Line> lines, LocalDate issuedOn);

    CancelResult cancel(String id, CancelReason reason);
}
