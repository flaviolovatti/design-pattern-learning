package designpatterns.concurrency.immutability.after;

/** Estoque com a checagem e a baixa dentro da mesma seção crítica: uma thread de cada vez. */
public final class LockedStock {

    private int units; // guardado por this

    public LockedStock(int units) {
        this.units = units;
    }

    public synchronized boolean tryBuy() {
        if (units > 0) {
            units--;
            return true;
        }
        return false;
    }

    public synchronized int units() {
        return units;
    }
}
