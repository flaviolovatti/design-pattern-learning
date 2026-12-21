package designpatterns.architecture.optimisticlock.before;

import designpatterns.architecture.optimisticlock.Database;
import designpatterns.architecture.optimisticlock.Row;

/**
 * Antes, segunda tentativa: alguém notou o problema e pôs uma conferência no código. Lê a versão atual,
 * compara com a que a tela carregou e só então grava. São dois comandos separados, e entre eles cabe
 * o salvar de outra pessoa: a janela é pequena, mas em produção ela acontece.
 */
public final class CheckThenUpdateService {

    private final Database db;

    public CheckThenUpdateService(Database db) {
        this.db = db;
    }

    public Row open(String sku) {
        return db.select(sku);
    }

    /** Devolve "salvo" ou o motivo da recusa. */
    public String save(Row edited) {
        Row current = db.select(edited.sku());           // 1. confere
        if (current.version() != edited.version()) {
            return "recusado: alguém salvou antes (v" + current.version() + ")";
        }
        db.updateBlind(edited);                          // 2. grava, sem conferir de novo
        return "salvo";
    }
}
