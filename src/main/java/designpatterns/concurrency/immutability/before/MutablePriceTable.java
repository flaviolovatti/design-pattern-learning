package designpatterns.concurrency.immutability.before;

import designpatterns.concurrency.immutability.Sample;

import java.util.HashMap;
import java.util.Map;
import java.util.function.LongUnaryOperator;

/**
 * A tabela de preços como um HashMap compartilhado, reajustado no lugar, item por item.
 * Quem lê no meio do reajuste vê parte nova e parte velha; e um HashMap alterado por uma
 * thread enquanto outra lê pode até se corromper.
 */
public final class MutablePriceTable {

    private final Map<String, Long> prices = new HashMap<>(Sample.prices());

    public long price(String sku) {
        return prices.get(sku);
    }

    public void set(String sku, long cents) {
        prices.put(sku, cents);
    }

    /** Grava um item de cada vez. */
    public void reprice(LongUnaryOperator change) {
        for (String sku : Sample.prices().keySet()) {
            set(sku, change.applyAsLong(price(sku)));
        }
    }

    public long kitTotal() {
        return price(Sample.KEYBOARD) + price(Sample.MOUSE);
    }
}
