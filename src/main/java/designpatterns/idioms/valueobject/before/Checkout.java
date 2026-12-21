package designpatterns.idioms.valueobject.before;

import java.util.List;

/** Antes: soma long com long, sem olhar a moeda, e rateia o cupom com divisão inteira. */
public final class Checkout {

    private Checkout() {
    }

    public static long totalCents(List<Item> items) {
        long total = 0;
        for (Item i : items) {
            total += i.lineCents();   // a moeda está ali do lado, e ninguém olha
        }
        return total;
    }

    /** Divide igualmente: 1000 / 3 = 333, e o centavo que sobra some. */
    public static long[] splitEqually(long discountCents, int parts) {
        long[] out = new long[parts];
        for (int i = 0; i < parts; i++) {
            out[i] = discountCents / parts;
        }
        return out;
    }

    /** Proporcional ao valor de cada item, com divisão inteira em cada um. */
    public static long[] splitByValue(long discountCents, long[] lineCents) {
        long total = 0;
        for (long c : lineCents) {
            total += c;
        }
        long[] out = new long[lineCents.length];
        for (int i = 0; i < lineCents.length; i++) {
            out[i] = discountCents * lineCents[i] / total;
        }
        return out;
    }
}
