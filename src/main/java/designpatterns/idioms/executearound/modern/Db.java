package designpatterns.idioms.executearound.modern;

import designpatterns.idioms.executearound.Conn;
import designpatterns.idioms.executearound.Pool;

import java.sql.SQLException;

/**
 * Moderno: a transação como AutoCloseable. O try-with-resources fecha sempre e guarda as exceções
 * suprimidas sozinho; o close() faz ROLLBACK se ninguém chamou commit(). Um return no meio fica seguro.
 */
public final class Db {

    private final Pool pool;

    public Db(Pool pool) {
        this.pool = pool;
    }

    /** O trabalho com exceção checada, que as interfaces do JDK (Function, Supplier) não aceitam. */
    @FunctionalInterface
    public interface SqlWork<T> {
        T run(Conn c) throws SQLException;
    }

    public final class Tx implements AutoCloseable {
        private final Conn conn = pool.acquire();
        private boolean committed;

        private Tx() {
            conn.begin();
        }

        public Conn conn() {
            return conn;
        }

        public void commit() {
            conn.commit();
            committed = true;
        }

        @Override
        public void close() {
            if (!committed) {
                conn.rollback();
            }
            conn.close();
        }
    }

    public Tx begin() {
        return new Tx();
    }

    /** O mesmo Execute Around do clássico, agora em seis linhas. */
    public <T> T inTransaction(SqlWork<T> work) throws SQLException {
        try (Tx tx = begin()) {
            T result = work.run(tx.conn());
            tx.commit();
            return result;
        }
    }
}
