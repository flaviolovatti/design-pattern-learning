package designpatterns.creational.singleton.after;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * DEPOIS: as quatro formas corretas de um singleton em Java, cada uma com o seu custo.
 * Todas contam quantas vezes o construtor rodou, para a demo provar que é uma vez só.
 */
public final class Singletons {

    private Singletons() {
    }

    /** 1. Eager: criado quando a classe é carregada. A JVM garante a segurança entre threads. */
    public static final class Eager {
        public static final AtomicInteger constructed = new AtomicInteger();
        private static final Eager INSTANCE = new Eager();
        private Eager() { constructed.incrementAndGet(); }
        public static Eager get() { return INSTANCE; }
    }

    /**
     * 2. Holder idiom (initialization-on-demand): preguiçoso e sem lock.
     * A classe interna só é carregada no primeiro {@code get()}, e a carga de classe já é thread-safe.
     */
    public static final class Holder {
        public static final AtomicInteger constructed = new AtomicInteger();
        private Holder() {
            constructed.incrementAndGet();
            sleep();
        }
        private static final class Lazy {
            static final Holder INSTANCE = new Holder();
        }
        public static Holder get() { return Lazy.INSTANCE; }
    }

    /**
     * 3. Double-checked locking. Só funciona com {@code volatile} (desde o Java 5): sem ele,
     * outra thread pode ver a referência publicada antes de o construtor terminar.
     * Hoje quase nunca é a melhor opção; aparece aqui porque aparece em entrevista.
     */
    public static final class DoubleChecked {
        public static final AtomicInteger constructed = new AtomicInteger();
        private static volatile DoubleChecked instance;
        private DoubleChecked() {
            constructed.incrementAndGet();
            sleep();
        }
        public static DoubleChecked get() {
            DoubleChecked local = instance;          // uma leitura volátil no caminho rápido
            if (local == null) {
                synchronized (DoubleChecked.class) {
                    local = instance;
                    if (local == null) instance = local = new DoubleChecked();
                }
            }
            return local;
        }
    }

    /**
     * 4. Enum (Effective Java, item 3). Thread-safe, serializável sem truques
     * e imune a reflexão: a JVM proíbe instanciar enum por {@code Constructor.newInstance}.
     */
    public enum EnumSingleton {
        INSTANCE;

        private long next = 1;

        public synchronized long nextId() {
            return next++;
        }
    }

    private static void sleep() {
        try {
            Thread.sleep(20);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
