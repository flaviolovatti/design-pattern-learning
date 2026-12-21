package designpatterns.concurrency.immutability.after;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Estoque sem lock: compareAndSet só grava se o valor ainda é o que foi lido.
 * Se outra thread comprou no meio, o CAS falha e o laço relê; ninguém bloqueia ninguém.
 */
public final class AtomicStock {

    private final AtomicInteger units;

    public AtomicStock(int units) {
        this.units = new AtomicInteger(units);
    }

    public boolean tryBuy() {
        while (true) {
            int seen = units.get();
            if (seen == 0) {
                return false;
            }
            if (units.compareAndSet(seen, seen - 1)) {
                return true;
            }
        }
    }

    public int units() {
        return units.get();
    }
}
