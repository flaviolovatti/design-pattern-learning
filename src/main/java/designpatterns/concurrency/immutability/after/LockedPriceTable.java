package designpatterns.concurrency.immutability.after;

import designpatterns.concurrency.immutability.Sample;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.LongUnaryOperator;

/**
 * Tabela de preços com ReadWriteLock: muitas leituras ao mesmo tempo, e o reajuste inteiro
 * sob a trava de escrita. Quem lê vê a tabela toda antes ou toda depois, nunca metade.
 */
public final class LockedPriceTable {

    private final Map<String, Long> prices = new HashMap<>(Sample.prices());
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    public void reprice(LongUnaryOperator change) {
        lock.writeLock().lock();
        try {
            for (String sku : Sample.prices().keySet()) {
                prices.put(sku, change.applyAsLong(prices.get(sku)));
            }
        } finally {
            lock.writeLock().unlock();
        }
    }

    /** Os dois preços do kit lidos sob a mesma trava de leitura. */
    public long[] kitPrices() {
        lock.readLock().lock();
        try {
            return new long[] {prices.get(Sample.KEYBOARD), prices.get(Sample.MOUSE)};
        } finally {
            lock.readLock().unlock();
        }
    }

    public long kitTotal() {
        long[] p = kitPrices();
        return p[0] + p[1];
    }
}
