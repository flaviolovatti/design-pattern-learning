package designpatterns.architecture.aggregate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Banco de mentira que só contabiliza: quantas linhas cada transação leu e quais linhas ela travou para escrever.
 * Fora de uma transação, leituras e travas não contam (é a montagem dos dados da demo).
 */
public final class Database {

    /** Quanto tempo cada transação segura as suas travas, para estimar a fila numa linha disputada. */
    public static final int LOCK_MS = 20;

    public record Tx(String label, int reads, Set<String> locks, boolean committed) { }

    public record Hot(String key, int txs) {
        /** Todas chegam juntas e a linha atende uma por vez: a k-ésima espera k × LOCK_MS. */
        public long maxWaitMs() {
            return (long) (txs - 1) * LOCK_MS;
        }

        public long avgWaitMs() {
            return (long) (txs - 1) * LOCK_MS / 2;
        }
    }

    private final List<Tx> log = new ArrayList<>();
    private String label;
    private int reads;
    private Set<String> locks;

    public void begin(String label) {
        if (this.label != null) {
            throw new IllegalStateException("transação aberta: " + this.label);
        }
        this.label = label;
        this.reads = 0;
        this.locks = new LinkedHashSet<>();
    }

    public void read(int rows) {
        if (label != null) {
            reads += rows;
        }
    }

    public void lock(String key) {
        if (label != null) {
            locks.add(key);
        }
    }

    public Tx commit() {
        return end(true);
    }

    public Tx rollback() {
        return end(false);
    }

    private Tx end(boolean committed) {
        Tx tx = new Tx(label, reads, Collections.unmodifiableSet(locks), committed);
        log.add(tx);
        label = null;
        return tx;
    }

    public List<Tx> transactions(String labelPrefix) {
        return log.stream().filter(t -> t.label().startsWith(labelPrefix)).toList();
    }

    /** A linha travada pelo maior número de transações do grupo. */
    public static Hot hottest(List<Tx> txs) {
        Map<String, Integer> count = new HashMap<>();
        txs.forEach(t -> t.locks().forEach(k -> count.merge(k, 1, Integer::sum)));
        return count.entrySet().stream()
                .max(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry.comparingByKey()))
                .map(e -> new Hot(e.getKey(), e.getValue()))
                .orElse(new Hot("—", 0));
    }
}
