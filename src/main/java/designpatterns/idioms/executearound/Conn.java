package designpatterns.idioms.executearound;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Uma conexão do pool. As escritas ficam pendentes até o commit, como numa transação de verdade.
 * Fechar com transação aberta faz COMMIT do que estava pendente: é o que alguns drivers fazem
 * (o do Oracle, por exemplo), e é o pior caso para quem esquece o rollback.
 */
public final class Conn {

    private final Pool pool;
    private final Store store;
    private final List<Runnable> pending = new ArrayList<>();
    private boolean inTx;
    private boolean closed;

    Conn(Pool pool, Store store) {
        this.pool = pool;
        this.store = store;
    }

    public void begin() {
        inTx = true;
    }

    /** UPDATE orders SET status = 'CANCELADO': recusa pedido que já saiu para entrega. */
    public void cancel(String orderId) throws SQLException {
        store.tick();
        if (store.status(orderId) == Sample.Status.ENVIADO) {
            throw new SQLException(orderId + " já foi enviado: trigger recusou o cancelamento");
        }
        pending.add(() -> store.setStatus(orderId, Sample.Status.CANCELADO));
    }

    /** INSERT INTO orders: o checkout de um pedido novo. */
    public void insertOrder(String orderId) {
        store.tick();
        pending.add(() -> store.putOrder(orderId, Sample.Status.PAGO));
    }

    /** UPDATE stock SET qty = qty + ? WHERE cd = ? */
    public void move(String cd, int delta) {
        store.tick();
        pending.add(() -> store.addStock(cd, delta));
    }

    public boolean isActive(String cd) {
        store.tick();
        return store.isActive(cd);
    }

    public void commit() {
        pending.forEach(Runnable::run);
        pending.clear();
        inTx = false;
        pool.commits++;
    }

    public void rollback() {
        pending.clear();
        inTx = false;
        pool.rollbacks++;
    }

    public boolean inTransaction() {
        return inTx;
    }

    public void close() {
        if (closed) {
            return;
        }
        if (inTx && !pending.isEmpty()) {
            pending.forEach(Runnable::run);   // o driver decide: COMMIT implícito
            pending.clear();
            pool.implicitCommits++;
        }
        inTx = false;
        closed = true;
        pool.released();
    }
}
