package designpatterns.architecture.servicelayer.after;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** O que o serviço precisa do mundo de fora. Ele depende destas interfaces, não do banco nem do gateway. */
public final class Ports {

    private Ports() {
    }

    public interface OrderRepository {
        Optional<Order> findById(String id);

        List<Order> all();

        void save(Order order);
    }

    public interface Payments {
        /** Estorna a cobrança do pedido; devolve o valor. Pode falhar (gateway fora do ar). */
        long refund(String orderId);
    }

    public interface Inventory {
        void release(String orderId, String sku, int units);
    }

    public interface Notifier {
        void send(String customer, String text);
    }

    public interface AuditLog {
        void record(String line);
    }

    public interface Transactions {
        <T> T inTransaction(Supplier<T> work);
    }
}
