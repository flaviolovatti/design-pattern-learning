package designpatterns.concurrency.futures;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CancellationException;

/**
 * Os quatro serviços que a página do produto consulta, com latência simulada e um defeito opcional.
 * Também anota cada chamada (início, fim, desfecho) para a demo mostrar quem continuou rodando depois da resposta.
 */
public final class Catalog {

    public static final String SKU = "NB-1400";

    public static final long PRICE_MS = 120;
    public static final long STOCK_MS = 80;
    public static final long REVIEWS_MS = 150;
    public static final long FREIGHT_MS = 200;
    /** Um serviço fora do ar responde rápido: conexão recusada. */
    public static final long REVIEWS_DOWN_MS = 40;
    public static final long STOCK_DOWN_MS = 30;

    public record Price(long cents) { }

    public record Freight(long cents, int days) { }

    /** Nota em décimos (46 = 4,6) e quantidade de avaliações. */
    public record Reviews(int tenths, int count) { }

    /** O defeito do dia. */
    public enum Trouble {
        NONE("tudo no ar"),
        REVIEWS_DOWN("avaliações fora do ar"),
        FREIGHT_HANGS("frete travado (não responde)"),
        STOCK_DOWN("estoque fora do ar");

        public final String label;

        Trouble(String label) {
            this.label = label;
        }
    }

    public static final class ServiceDown extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public ServiceDown(String service) {
            super(service + ": 503 Service Unavailable");
        }
    }

    /** Uma chamada feita: fim nulo quando ela nunca terminou. */
    public record Call(String name, long start, Long end, String outcome) { }

    private final SimClock clock;
    private final Trouble trouble;
    private final List<Call> calls = new ArrayList<>();

    public Catalog(SimClock clock, Trouble trouble) {
        this.clock = clock;
        this.trouble = trouble;
    }

    public Price price(String sku) {
        return call("preço", PRICE_MS, false, false, () -> new Price(129_900));
    }

    public int stock(String sku) {
        boolean down = trouble == Trouble.STOCK_DOWN;
        return call("estoque", down ? STOCK_DOWN_MS : STOCK_MS, down, false, () -> 7);
    }

    public Reviews reviews(String sku) {
        boolean down = trouble == Trouble.REVIEWS_DOWN;
        return call("avaliações", down ? REVIEWS_DOWN_MS : REVIEWS_MS, down, false, () -> new Reviews(46, 312));
    }

    public Freight freight(String sku) {
        boolean hangs = trouble == Trouble.FREIGHT_HANGS;
        return call("frete", hangs ? SimClock.FOREVER : FREIGHT_MS, false, hangs, () -> new Freight(2_490, 3));
    }

    private <T> T call(String name, long ms, boolean fails, boolean hangs, java.util.function.Supplier<T> value) {
        long start = clock.now();
        int index = record(new Call(name, start, null, hangs ? "presa" : "rodando"));
        try {
            clock.sleep(ms);
        } catch (InterruptedException e) {
            update(index, new Call(name, start, clock.now(), "cancelada"));
            throw new CancellationException(name + ": interrompida");
        }
        if (fails) {
            update(index, new Call(name, start, clock.now(), "falhou"));
            throw new ServiceDown(name);
        }
        update(index, new Call(name, start, clock.now(), "ok"));
        return value.get();
    }

    private synchronized int record(Call c) {
        calls.add(c);
        return calls.size() - 1;
    }

    private synchronized void update(int index, Call c) {
        calls.set(index, c);
    }

    /** Em ordem de início e, no mesmo instante, na ordem da página (as threads podem largar em qualquer ordem). */
    private static final List<String> PAGE_ORDER = List.of("preço", "estoque", "avaliações", "frete");
    private static final java.util.Comparator<Call> ORDER = java.util.Comparator.comparingLong(Call::start)
            .thenComparingInt(c -> PAGE_ORDER.indexOf(c.name()));

    public synchronized List<Call> calls() {
        return calls.stream().sorted(ORDER).toList();
    }

    /** Chamadas que ainda estavam rodando quando a página respondeu (ou que nunca terminaram). */
    public synchronized List<Call> runningAfter(long answeredAt) {
        return calls.stream().filter(c -> c.end() == null || c.end() > answeredAt).sorted(ORDER).toList();
    }
}
