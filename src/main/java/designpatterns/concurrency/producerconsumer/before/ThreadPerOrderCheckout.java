package designpatterns.concurrency.producerconsumer.before;

import designpatterns.concurrency.producerconsumer.Job;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Antes (a): o checkout dispara uma thread nova para cada trabalho do pedido e volta a atender o cliente.
 * Funciona no dia a dia. No pico, o número de threads vivas acompanha pedidos × latência, e não há teto.
 */
public final class ThreadPerOrderCheckout {

    private final Consumer<Job> service;
    private final List<Thread> started = new ArrayList<>();
    private final AtomicInteger live = new AtomicInteger();
    private final AtomicInteger peakLive = new AtomicInteger();

    public ThreadPerOrderCheckout(Consumer<Job> service) {
        this.service = service;
    }

    public void placeOrder(long orderId) {
        for (Job job : Job.of(orderId)) {
            Thread t = new Thread(() -> {            // uma thread de plataforma por trabalho: ~1 MB de pilha reservada
                peakLive.accumulateAndGet(live.incrementAndGet(), Math::max);
                try {
                    service.accept(job);
                } finally {
                    live.decrementAndGet();
                }
            }, "job-" + job);
            started.add(t);
            t.start();
        }
    }

    public void awaitAll() throws InterruptedException {
        for (Thread t : started) t.join();
    }

    public int threadsCreated() {
        return started.size();
    }

    public int peakLive() {
        return peakLive.get();
    }
}
