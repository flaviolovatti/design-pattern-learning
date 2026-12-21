package designpatterns.architecture.optimisticlock.after;

import designpatterns.architecture.optimisticlock.Clock;
import designpatterns.architecture.optimisticlock.Database;
import designpatterns.architecture.optimisticlock.Row;

/**
 * Para comparar: o Pessimistic Offline Lock impede o conflito em vez de detectá-lo. Abrir a tela grava um
 * lock com dono e expiração; quem chega depois fica em modo leitura. O custo aparece quando alguém abre
 * e sai para almoçar: o registro fica preso até o lock expirar, e quem tinha o lock pode voltar e
 * descobrir que perdeu.
 */
public final class PessimisticOfflineLock {

    public static final int TTL_MINUTES = 30;

    /** O lock que a tela tinha expirou e foi para outra pessoa: salvar agora apagaria a edição dela. */
    public static final class LockLostException extends RuntimeException {
        @java.io.Serial
        private static final long serialVersionUID = 1L;

        public LockLostException(String message) {
            super(message);
        }
    }

    private final Database db;
    private final Clock clock;

    public PessimisticOfflineLock(Database db, Clock clock) {
        this.db = db;
        this.clock = clock;
    }

    /** Abre para edição. Se outra pessoa segura o lock, devolve null e a tela abre só para leitura. */
    public Row openForEdit(String sku, String user) {
        Database.Lock lock = db.tryLock(sku, user, clock.now(), TTL_MINUTES);
        return lock.owner().equals(user) ? db.select(sku) : null;
    }

    public Database.Lock holder(String sku) {
        return db.lockOf(sku).orElse(null);
    }

    public void save(String user, Row edited) {
        Database.Lock lock = db.lockOf(edited.sku()).orElse(null);
        if (lock == null || !lock.owner().equals(user) || lock.expiresAt() <= clock.now()) {
            throw new LockLostException(lock != null && !lock.owner().equals(user)
                    ? "o lock de " + user + " expirou e agora é de " + lock.owner() + " (até " + Clock.hhmm(lock.expiresAt()) + ")"
                    : "o lock de " + user + " expirou");
        }
        db.updateBlind(edited);   // com o lock, ninguém mais grava; a versão não precisa estar no WHERE
        db.unlock(edited.sku(), user);
    }
}
