package designpatterns.idioms.executearound.before;

import designpatterns.idioms.executearound.Conn;
import designpatterns.idioms.executearound.Pool;

/** Checkout: a cópia "certa" do try/finally. Esta fecha a conexão em qualquer caminho. */
public final class CheckoutService {

    private final Pool pool;

    public CheckoutService(Pool pool) {
        this.pool = pool;
    }

    public String place(String orderId) {
        Conn c;
        try {
            c = pool.acquire();
        } catch (IllegalStateException e) {
            return "💥 " + e.getMessage();
        }
        try {
            c.begin();
            c.insertOrder(orderId);
            c.commit();
            return "pedido " + orderId + " gravado";
        } finally {
            c.close();
        }
    }
}
