package designpatterns.idioms.executearound.before;

import designpatterns.idioms.executearound.Conn;
import designpatterns.idioms.executearound.Pool;

import java.sql.SQLException;

/**
 * Cancelamento pelo app: a cópia do try/finally que perdeu o finally.
 * No caminho feliz fecha; quando o banco recusa, a conexão nunca volta para o pool.
 */
public final class CancelService {

    private final Pool pool;

    public CancelService(Pool pool) {
        this.pool = pool;
    }

    public String cancel(String orderId) {
        Conn c;
        try {
            c = pool.acquire();
        } catch (IllegalStateException e) {
            return "💥 " + e.getMessage();
        }
        try {
            c.begin();
            c.cancel(orderId);
            c.commit();
            c.close();
            return "cancelado";
        } catch (SQLException e) {
            return "recusado: " + e.getMessage();   // sem rollback e sem close: a conexão vazou
        }
    }
}
