package designpatterns.concurrency.immutability.modern;

import designpatterns.concurrency.immutability.Sample;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.LongUnaryOperator;

/**
 * Moderno: a tabela de preços é um valor imutável, e o reajuste publica uma versão nova inteira
 * (copy-on-write). Quem lê pega uma referência e lê tudo dela: a versão não muda debaixo dele.
 */
public final class Prices {

    private Prices() {
    }

    /** Uma versão da tabela. Map.copyOf faz uma cópia imutável: ninguém altera depois de publicada. */
    public record PriceTable(int version, Map<String, Long> prices) {

        public PriceTable {
            prices = Map.copyOf(prices);
        }

        public static PriceTable initial() {
            return new PriceTable(1, Sample.prices());
        }

        public long price(String sku) {
            return prices.get(sku);
        }

        public long kitTotal() {
            return price(Sample.KEYBOARD) + price(Sample.MOUSE);
        }

        /** Monta a versão seguinte longe dos leitores; a atual continua intacta. */
        public PriceTable repriced(LongUnaryOperator change) {
            Map<String, Long> next = new LinkedHashMap<>();
            for (String sku : Sample.prices().keySet()) {
                next.put(sku, change.applyAsLong(price(sku)));
            }
            return new PriceTable(version + 1, next);
        }
    }

    /** O único ponto mutável: uma referência atômica para a versão vigente. */
    public static final class PriceBoard {
        private final AtomicReference<PriceTable> current = new AtomicReference<>(PriceTable.initial());

        /** O leitor pega a versão uma vez e lê tudo dela. */
        public PriceTable current() {
            return current.get();
        }

        /** updateAndGet pode chamar a função mais de uma vez se houver disputa: ela precisa ser pura. */
        public PriceTable reprice(LongUnaryOperator change) {
            return current.updateAndGet(t -> t.repriced(change));
        }

        /** Publica uma versão já montada. */
        public void publish(PriceTable next) {
            current.set(next);
        }
    }
}
