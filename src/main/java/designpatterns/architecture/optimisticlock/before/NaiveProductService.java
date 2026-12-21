package designpatterns.architecture.optimisticlock.before;

import designpatterns.architecture.optimisticlock.Database;
import designpatterns.architecture.optimisticlock.Row;

/**
 * Antes: a tela carrega o produto, a pessoa edita por alguns minutos e o salvar grava o objeto inteiro.
 * O UPDATE não olha a versão, então quem salva por último apaga, sem saber, o que o outro salvou no meio.
 */
public final class NaiveProductService {

    private final Database db;

    public NaiveProductService(Database db) {
        this.db = db;
    }

    /** Request 1: abre a tela de edição. */
    public Row open(String sku) {
        return db.select(sku);
    }

    /** Request 2, minutos depois: grava o que está na tela. */
    public void save(Row edited) {
        db.updateBlind(edited);
    }
}
