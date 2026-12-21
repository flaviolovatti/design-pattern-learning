package designpatterns.concurrency.immutability.modern;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Moderno para contadores: a imutabilidade sozinha não resolve um contador compartilhado.
 * O estado é um record imutável, e a troca de versão é um compareAndSet: quem perdeu a
 * disputa relê e decide de novo, sem lock e sem venda a mais.
 */
public final class Stocks {

    private Stocks() {
    }

    public sealed interface Purchase permits Sold, SoldOut { }

    public record Sold(int left) implements Purchase { }

    public record SoldOut() implements Purchase { }

    public record Stock(int units) {
        public Stock {
            if (units < 0) {
                throw new IllegalArgumentException("estoque negativo: " + units);
            }
        }
    }

    /** Um SKU: a referência atômica para a versão atual do estoque. */
    public static final class StockCell {
        private final AtomicReference<Stock> ref;

        public StockCell(int units) {
            ref = new AtomicReference<>(new Stock(units));
        }

        public Purchase tryBuy() {
            while (true) {
                Stock seen = ref.get();
                if (seen.units() == 0) {
                    return new SoldOut();
                }
                Stock next = new Stock(seen.units() - 1);
                if (ref.compareAndSet(seen, next)) {
                    return new Sold(next.units());
                }
            }
        }

        public Stock current() {
            return ref.get();
        }

        /** Para o passo a passo da demo: grava só se a versão ainda é a que foi lida. */
        public boolean compareAndSet(Stock seen, Stock next) {
            return ref.compareAndSet(seen, next);
        }
    }

    /** Os dois depósitos num valor só: a transferência troca o par inteiro de uma vez. */
    public record Warehouses(int sp, int rj) {
        public Warehouses move(String from, int qty) {
            return "SP".equals(from) ? new Warehouses(sp - qty, rj + qty) : new Warehouses(sp + qty, rj - qty);
        }

        public int total() {
            return sp + rj;
        }
    }

    public static final class Depots {
        private final AtomicReference<Warehouses> ref;

        public Depots(int sp, int rj) {
            ref = new AtomicReference<>(new Warehouses(sp, rj));
        }

        /** Sem lock, não há ordem de lock para errar: não existe deadlock possível aqui. */
        public Warehouses transfer(String from, int qty) {
            return ref.updateAndGet(w -> w.move(from, qty));
        }

        public Warehouses current() {
            return ref.get();
        }

        public boolean compareAndSet(Warehouses seen, Warehouses next) {
            return ref.compareAndSet(seen, next);
        }
    }
}
