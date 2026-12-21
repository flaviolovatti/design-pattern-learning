package designpatterns.idioms.executearound.after;

import designpatterns.idioms.executearound.Pool;

import java.sql.SQLException;

/**
 * Transferência com Execute Around. Atenção à regra do helper: voltar normalmente é COMMIT.
 * Por isso o destino inativo é uma exceção, e não um return no meio do trabalho.
 */
public final class TransferService {

    private final Pool pool;

    public TransferService(Pool pool) {
        this.pool = pool;
    }

    public String transfer(String from, String to, int qty) {
        try {
            return Transactions.inTransaction(pool, c -> {
                c.move(from, -qty);
                if (!c.isActive(to)) {
                    throw new IllegalArgumentException("destino " + to + " inativo");
                }
                c.move(to, qty);
                return "ok";
            });
        } catch (IllegalArgumentException | SQLException e) {
            return e.getMessage() + " (ROLLBACK)";
        }
    }
}
