package designpatterns.concurrency.producerconsumer;

/**
 * Os números do pico de Black Friday que o {@link PeakSimulator} usa. Ficam num lugar só para a demo
 * e a página citarem os mesmos valores.
 */
public final class Peak {

    private Peak() {
    }

    /** Pedidos por segundo durante o pico (o normal da loja é 200). */
    public static final int ORDERS_PER_SECOND = 2_000;
    /** Duração do pico, em segundos de tempo simulado. */
    public static final int SECONDS = 60;
    /** Teto de threads de plataforma que o sistema operacional deixa o processo criar. */
    public static final int OS_THREAD_LIMIT = 4_096;
    /** Pilha reservada por thread de plataforma (o -Xss padrão em Linux 64 bits). */
    public static final int STACK_MB = 1;
    /** Quanto um trabalho parado na fila ocupa no heap (o pedido serializado, estimativa). */
    public static final int JOB_KB = 4;
    /** Heap do serviço de checkout. */
    public static final int HEAP_MB = 512;
    /** Consumidores da fila caseira do "antes". */
    public static final int HOMEMADE_WORKERS = 200;
    /** Pool fixo e capacidade da fila do "depois". */
    public static final int POOL_THREADS = 1_000;
    public static final int QUEUE_CAPACITY = 20_000;
    /** Conexões simultâneas que o provedor de e-mail aceita. */
    public static final int EMAIL_CONNECTIONS = 1_000;
}
