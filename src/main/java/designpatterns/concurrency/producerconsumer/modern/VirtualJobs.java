package designpatterns.concurrency.producerconsumer.modern;

import designpatterns.concurrency.producerconsumer.EmailProvider;
import designpatterns.concurrency.producerconsumer.Job;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.stream.IntStream;

/**
 * Moderno (Java 21): uma virtual thread por trabalho (JEP 444). Bloquear numa chamada de I/O deixou de prender
 * uma thread do sistema operacional, então "uma thread por tarefa" volta a ser barato e o pool fixo sai de cena.
 * O que não sai de cena é o limite do serviço do outro lado: ele agora vem de um {@link Semaphore}.
 */
public final class VirtualJobs {

    private VirtualJobs() {
    }

    /** O resultado de um envio, como dado: quem chama trata os dois casos com um switch exaustivo. */
    public sealed interface Outcome {
        record Sent(Job job, boolean virtual) implements Outcome { }

        record Rejected(Job job, String reason) implements Outcome { }
    }

    /** Envia os e-mails dos pedidos, uma virtual thread por e-mail. {@code permits} = 0 significa sem semáforo. */
    public static List<Outcome> sendAll(int orders, EmailProvider provider, int permits) throws Exception {
        Semaphore limit = permits > 0 ? new Semaphore(permits, true) : null;
        List<Future<Outcome>> futures;
        try (ExecutorService exec = Executors.newVirtualThreadPerTaskExecutor()) {   // close() espera todas terminarem
            futures = IntStream.rangeClosed(1, orders)
                    .mapToObj(id -> new Job(id, Job.Kind.EMAIL))
                    .map(job -> exec.submit(() -> send(job, provider, limit)))
                    .toList();
            if (limit == null) {
                while (provider.attempts() < orders) Thread.sleep(1);   // todos já tentaram: solta os que foram aceitos
                provider.open();
            }
        }
        return futures.stream().map(VirtualJobs::join).toList();
    }

    private static Outcome send(Job job, EmailProvider provider, Semaphore limit) throws InterruptedException {
        if (limit != null) limit.acquire();          // espera a vez sem ocupar thread do SO
        try {
            return provider.send(job)
                    ? new Outcome.Sent(job, Thread.currentThread().isVirtual())
                    : new Outcome.Rejected(job, "429: conexões esgotadas");
        } finally {
            if (limit != null) limit.release();
        }
    }

    private static Outcome join(Future<Outcome> f) {
        try {
            return f.get();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
