package designpatterns.idioms.executearound.after;

import designpatterns.idioms.executearound.Conn;
import designpatterns.idioms.executearound.Pool;

import java.sql.SQLException;

/**
 * Execute Around para transações: pega a conexão, abre a transação, empresta a conexão ao trabalho
 * e decide uma vez só: o trabalho voltou normalmente → COMMIT; lançou → ROLLBACK. A conexão sempre volta.
 */
public final class Transactions {

    private Transactions() {
    }

    /** O trabalho que roda dentro da transação. */
    public interface Work<T> {
        T run(Conn c) throws SQLException;
    }

    public static <T> T inTransaction(Pool pool, Work<T> work) throws SQLException {
        Conn c = pool.acquire();
        try {
            c.begin();
            T result = work.run(c);
            c.commit();
            return result;
        } catch (SQLException | RuntimeException | Error e) {
            c.rollback();
            throw e;
        } finally {
            c.close();
        }
    }
}
