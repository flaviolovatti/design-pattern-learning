package designpatterns.idioms.executearound.modern;

/**
 * A transferência escrita com o Tx direto. O return do meio sai sem commit(),
 * e o close() do try-with-resources faz ROLLBACK: o padrão seguro é o padrão.
 */
public final class Stock {

    private final Db db;

    public Stock(Db db) {
        this.db = db;
    }

    public String transfer(String from, String to, int qty) {
        try (Db.Tx tx = db.begin()) {
            tx.conn().move(from, -qty);
            if (!tx.conn().isActive(to)) {
                return "destino " + to + " inativo (ROLLBACK no close)";
            }
            tx.conn().move(to, qty);
            tx.commit();
            return "ok";
        }
    }
}
