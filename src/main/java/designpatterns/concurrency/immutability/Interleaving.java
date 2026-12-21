package designpatterns.concurrency.immutability;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Um escalonador de mentira, para reproduzir condições de corrida sempre do mesmo jeito.
 * Cada "thread" é uma fila de passos; a ordem de execução é dada por quem chama, como o
 * escalonador do sistema operacional poderia escolher. Corridas reais variam a cada execução;
 * aqui a intercalação perigosa é escolhida de propósito, e o resultado é sempre o mesmo.
 */
public final class Interleaving {

    /** Um passo indivisível. Devolve o texto do log; lança {@link Blocked} se precisa esperar. */
    @FunctionalInterface
    public interface Step extends Supplier<String> {
    }

    /** O passo não pôde rodar: o lock está com outra thread. */
    public static final class Blocked extends RuntimeException {
        private static final long serialVersionUID = 1L;

        Blocked(String why) {
            super(why, null, false, false);
        }
    }

    /** Lock simulado com a mesma regra de um lock de verdade: um dono por vez. */
    public static final class SimLock {
        private final String name;
        private String owner;

        public SimLock(String name) {
            this.name = name;
        }

        public void lock(String who) {
            if (owner != null && !owner.equals(who)) {
                throw new Blocked(who + " espera o lock " + name + " (está com " + owner + ")");
            }
            owner = who;
        }

        public void unlock() {
            owner = null;
        }
    }

    private final Map<String, Deque<Step>> workers = new LinkedHashMap<>();
    private final List<String> log = new ArrayList<>();
    private final Map<String, String> waiting = new LinkedHashMap<>();
    private boolean deadlock;

    public Interleaving worker(String name, Step... steps) {
        workers.put(name, new ArrayDeque<>(List.of(steps)));
        return this;
    }

    /**
     * Roda um passo de cada thread na ordem pedida; depois termina o que sobrou, em rodízio.
     * Se ninguém consegue andar, é deadlock: o log diz quem espera quem, e a execução para.
     */
    public List<String> run(String... schedule) {
        for (String w : schedule) {
            step(w);
        }
        boolean progress = true;
        while (progress && workers.values().stream().anyMatch(d -> !d.isEmpty())) {
            progress = false;
            List<String> waits = new ArrayList<>();
            for (String w : workers.keySet()) {
                if (workers.get(w).isEmpty()) {
                    continue;
                }
                String why = step(w);
                if (why == null) {
                    progress = true;
                } else {
                    waits.add(why);
                }
            }
            if (!progress) {
                deadlock = true;
                log.add("💥 deadlock: " + String.join("; ", waits) + ". Ninguém anda, para sempre.");
            }
        }
        return List.copyOf(log);
    }

    public boolean deadlocked() {
        return deadlock;
    }

    /** Devolve null se o passo rodou, ou o motivo da espera. */
    private String step(String w) {
        Deque<Step> d = workers.get(w);
        if (d.isEmpty()) {
            return null;
        }
        try {
            String msg = d.peek().get();
            d.pop();
            waiting.remove(w);
            log.add(w + " │ " + msg);
            return null;
        } catch (Blocked b) {
            String why = b.getMessage();
            if (!why.equals(waiting.put(w, why))) {
                log.add(w + " │ ⏸ " + why);
            }
            return why;
        }
    }
}
