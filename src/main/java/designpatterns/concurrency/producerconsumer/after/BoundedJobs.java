package designpatterns.concurrency.producerconsumer.after;

import designpatterns.concurrency.producerconsumer.Job;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Depois: o Producer-Consumer clássico com as peças do JDK. Uma {@link ArrayBlockingQueue} com capacidade
 * entre o checkout (produtor) e um pool fixo de consumidores. Fila cheia é backpressure: {@link #submit} espera,
 * {@link #trySubmit} desiste depois do prazo e devolve false. {@link #shutdown} desliga sem perder item:
 * uma pílula de veneno por consumidor, atrás de tudo o que já estava na fila.
 */
public final class BoundedJobs {

    /** A pílula de veneno: quem a tira da fila sabe que acabou. */
    private static final Job POISON = new Job(-1, Job.Kind.EMAIL);

    private final BlockingQueue<Job> queue;
    private final ExecutorService pool;
    private final int workers;
    private final AtomicInteger produced = new AtomicInteger();
    private final AtomicInteger consumed = new AtomicInteger();
    private final AtomicInteger refused = new AtomicInteger();
    private volatile int peakQueue;

    public BoundedJobs(int capacity, int workers, Consumer<Job> service) {
        this.queue = new ArrayBlockingQueue<>(capacity);
        this.workers = workers;
        this.pool = Executors.newFixedThreadPool(workers);
        for (int i = 0; i < workers; i++) {
            pool.execute(() -> {
                try {
                    for (Job job = queue.take(); job != POISON; job = queue.take()) {   // take espera com while por dentro
                        service.accept(job);
                        consumed.incrementAndGet();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
    }

    /** Bloqueia o produtor enquanto a fila estiver cheia. */
    public void submit(Job job) throws InterruptedException {
        queue.put(job);
        produced.incrementAndGet();
        notePeak();
    }

    /** Espera até {@code timeoutMs} por espaço; se a fila continuar cheia, recusa e quem chamou decide o que fazer. */
    public boolean trySubmit(Job job, long timeoutMs) throws InterruptedException {
        if (queue.offer(job, timeoutMs, TimeUnit.MILLISECONDS)) {
            produced.incrementAndGet();
            notePeak();
            return true;
        }
        refused.incrementAndGet();
        return false;
    }

    private void notePeak() {
        int size = queue.size();
        if (size > peakQueue) peakQueue = size;
    }

    /** Desliga limpo: as pílulas entram atrás dos itens, os consumidores esvaziam a fila e saem. */
    public void shutdown() throws InterruptedException {
        for (int i = 0; i < workers; i++) queue.put(POISON);
        pool.shutdown();
        if (!pool.awaitTermination(30, TimeUnit.SECONDS)) {
            throw new IllegalStateException("consumidores não terminaram");
        }
    }

    public boolean terminated() { return pool.isTerminated(); }
    public int queued() { return queue.size(); }
    public int capacity() { return queue.size() + queue.remainingCapacity(); }
    public int produced() { return produced.get(); }
    public int consumed() { return consumed.get(); }
    public int refused() { return refused.get(); }
    public int peakQueue() { return peakQueue; }
}
