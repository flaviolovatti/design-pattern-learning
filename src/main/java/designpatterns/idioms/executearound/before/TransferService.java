package designpatterns.idioms.executearound.before;

import designpatterns.idioms.executearound.Conn;
import designpatterns.idioms.executearound.Pool;

/**
 * Transferência de estoque entre centros de distribuição. Fecha a conexão no finally,
 * mas o return do meio sai sem rollback, e o driver faz COMMIT do débito ao fechar.
 */
public final class TransferService {

    private final Pool pool;

    public TransferService(Pool pool) {
        this.pool = pool;
    }

    public String transfer(String from, String to, int qty) {
        Conn c = pool.acquire();
        try {
            c.begin();
            c.move(from, -qty);
            if (!c.isActive(to)) {
                return "destino " + to + " inativo";   // 💥 o débito da origem ficou pendente, sem rollback
            }
            c.move(to, qty);
            c.commit();
            return "ok";
        } finally {
            c.close();
        }
    }
}
