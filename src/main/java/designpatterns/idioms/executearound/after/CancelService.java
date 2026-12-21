package designpatterns.idioms.executearound.after;

import designpatterns.idioms.executearound.Pool;

import java.sql.SQLException;

/** O mesmo cancelamento, sem try/finally: só o que é do negócio. */
public final class CancelService {

    private final Pool pool;

    public CancelService(Pool pool) {
        this.pool = pool;
    }

    public String cancel(String orderId) {
        try {
            return Transactions.inTransaction(pool, c -> {
                c.cancel(orderId);
                return "cancelado";
            });
        } catch (SQLException e) {
            return "recusado: " + e.getMessage();
        } catch (IllegalStateException e) {
            return "💥 " + e.getMessage();
        }
    }
}
