package designpatterns.concurrency.immutability.before;

/**
 * O estoque de um SKU como um int compartilhado. O volatile garante que todas as threads vejam
 * o último valor gravado (visibilidade), mas não junta "ler, subtrair, gravar" num passo só.
 */
public final class UnsafeStock {

    private volatile int units;

    public UnsafeStock(int units) {
        this.units = units;
    }

    /** Parece uma operação; na JVM são três: ler, subtrair, gravar. */
    public void decrement() {
        write(read() - 1);
    }

    /** Checar e agir em dois passos: entre um e outro, outra thread pode levar a última unidade. */
    public boolean tryBuy() {
        if (read() > 0) {
            decrement();
            return true;
        }
        return false;
    }

    public int read() {
        return units;
    }

    public void write(int value) {
        units = value;
    }
}
