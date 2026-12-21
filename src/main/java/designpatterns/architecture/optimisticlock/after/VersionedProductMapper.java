package designpatterns.architecture.optimisticlock.after;

import designpatterns.architecture.optimisticlock.Database;
import designpatterns.architecture.optimisticlock.Row;

/**
 * Depois: o Optimistic Offline Lock mora no mapper. A leitura devolve a versão junto com os dados,
 * a tela guarda essa versão (num campo oculto, num ETag) e o UPDATE só vale se a linha ainda estiver nela.
 * Conferir e gravar viram um comando só, então a corrida do check-then-update some.
 */
public final class VersionedProductMapper {

    private final Database db;

    public VersionedProductMapper(Database db) {
        this.db = db;
    }

    public Row find(String sku) {
        return db.select(sku);
    }

    /** Grava se a linha ainda estiver na versão que a tela carregou; devolve a linha com a versão nova. */
    public Row save(Row edited) {
        int n = db.updateIfVersion(edited, edited.version());
        if (n == 0) {
            throw new OptimisticLockException(edited.sku(), edited.version(), db.peek(edited.sku()).version());
        }
        return edited.withVersion(edited.version() + 1);
    }
}
