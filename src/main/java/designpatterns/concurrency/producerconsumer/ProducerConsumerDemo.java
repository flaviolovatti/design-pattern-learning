package designpatterns.concurrency.producerconsumer;

import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.concurrency.producerconsumer.PeakSimulator.Result;
import designpatterns.concurrency.producerconsumer.after.BoundedJobs;
import designpatterns.concurrency.producerconsumer.before.HomemadeQueue;
import designpatterns.concurrency.producerconsumer.before.HomemadeWorker;
import designpatterns.concurrency.producerconsumer.before.ThreadPerOrderCheckout;
import designpatterns.concurrency.producerconsumer.modern.VirtualJobs;
import designpatterns.concurrency.producerconsumer.modern.VirtualJobs.Outcome;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * Demo do Producer-Consumer com os trabalhos assíncronos do checkout em 4 cenários.
 * Os números em escala vêm do {@link PeakSimulator} (tempo simulado); as execuções com threads de verdade
 * são montadas para dar sempre a mesma contagem. Acompanhe com docs/concurrency/44-producer-consumer.html.
 */
public class ProducerConsumerDemo {

    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_threadPerTask();
        scenario2_homemadeQueue();
        scenario3_boundedQueue();
        scenario4_virtualThreads();
    }

    static void scenario1_threadPerTask() throws InterruptedException {
        title("Cenário 1 — Antes: uma thread nova para cada trabalho");
        section("Dia comum: 30 pedidos, threads de verdade");
        var checkout = new ThreadPerOrderCheckout(job -> sleep(5));
        for (int id = 1; id <= 30; id++) checkout.placeOrder(id);
        checkout.awaitAll();
        say("%d threads criadas e terminadas: 3 por pedido (e-mail, nota fiscal, busca). Funciona.", checkout.threadsCreated());

        section("Simulado: o mesmo código no dia comum e no pico");
        Result normal = PeakSimulator.threadPerTask(200, Peak.OS_THREAD_LIMIT);
        Result peak = PeakSimulator.threadPerTask(Peak.ORDERS_PER_SECOND, Peak.OS_THREAD_LIMIT);
        say("200 pedidos/s   → pico de %,d threads vivas, %,d recusadas", normal.peakPlatformThreads(), normal.refusedThreads());
        say("%,d pedidos/s → pico de %,d threads vivas (o teto do SO), %,d recusadas",
                Peak.ORDERS_PER_SECOND, peak.peakPlatformThreads(), peak.refusedThreads());
        say("Threads vivas = pedidos por segundo × soma das latências (0,8 + 1,2 + 0,3 s): 2.000 × 2,3 = 4.600, acima do teto.");
        say("💥 %,d de %,d trabalhos caem em \"OutOfMemoryError: unable to create native thread\".", peak.refusedThreads(), peak.jobs());
        say("💥 %,d MB de pilha reservados só para esperar resposta de e-mail, nota e busca.", peak.reservedMb());
        say("Não existe um ponto onde dizer \"chega\": o número de threads é decidido pelo tráfego, não pelo código.");
    }

    static void scenario2_homemadeQueue() throws InterruptedException {
        title("Cenário 2 — Antes: a fila caseira com wait/notifyAll");
        section("O if no lugar do while");
        HomemadeQueue queue = new HomemadeQueue();
        AtomicInteger processed = new AtomicInteger();
        AtomicReference<Throwable> died = new AtomicReference<>();
        Thread c1 = new Thread(new HomemadeWorker(queue, job -> processed.incrementAndGet()), "consumidor-1");
        Thread c2 = new Thread(new HomemadeWorker(queue, job -> processed.incrementAndGet()), "consumidor-2");
        for (Thread c : List.of(c1, c2)) {
            c.setUncaughtExceptionHandler((t, e) -> died.set(e));
            c.start();
        }
        awaitState(c1, Thread.State.WAITING);
        awaitState(c2, Thread.State.WAITING);
        say("Os dois consumidores estão em wait(), com a fila vazia.");
        queue.put(new Job(1, Job.Kind.EMAIL));
        say("O checkout põe 1 trabalho e chama notifyAll(): os dois acordam.");
        while (died.get() == null) Thread.sleep(1);
        Thread dead = c1.isAlive() ? c2 : c1;
        Thread alive = dead == c1 ? c2 : c1;
        dead.join();
        say("Um deles pega o item. O outro passa pelo if sem conferir de novo e chama removeFirst() na lista vazia:");
        say("💥 %s morreu com %s, e ninguém foi avisado.", "um dos consumidores", died.get().getClass().getSimpleName());
        for (int id = 2; id <= 10; id++) queue.put(new Job(id, Job.Kind.EMAIL));
        while (processed.get() < 10) Thread.sleep(1);
        say("Mais 9 trabalhos: processados %d de 10, por %d consumidor vivo de 2. A vazão caiu pela metade em silêncio.",
                processed.get(), alive.isAlive() ? 1 : 0);
        alive.interrupt();
        alive.join();
        say("Com while, quem acorda confere de novo e volta a esperar. O JDK já faz isso dentro de ArrayBlockingQueue.take().");

        section("Simulado: a fila sem limite no pico, com 200 consumidores");
        int heapJobs = Peak.HEAP_MB * 1024 / Peak.JOB_KB;
        Result r = PeakSimulator.fixedPool("fila caseira sem limite", Peak.ORDERS_PER_SECOND, Peak.HOMEMADE_WORKERS,
                Integer.MAX_VALUE, heapJobs);
        say("Chegam 6.000 trabalhos/s; 200 consumidores dão conta de ~261/s (200 ÷ 0,767 s de latência média).");
        say("A fila cresce ~5.700 trabalhos por segundo, a %d KB cada, num heap de %d MB (cabem %,d).", Peak.JOB_KB, Peak.HEAP_MB, heapJobs);
        say("💥 OutOfMemoryError no segundo %,.1f do pico, com %,d trabalhos na fila: todos perdidos junto com o processo.",
                r.oomAtMs() / 1000.0, r.peakQueue());
    }

    static void scenario3_boundedQueue() throws InterruptedException {
        title("Cenário 3 — Depois: ArrayBlockingQueue limitada e pool fixo de consumidores");
        section("Backpressure: a fila cheia segura o produtor");
        CountDownLatch providerUp = new CountDownLatch(1);
        Consumer<Job> slowService = job -> await(providerUp);
        BoundedJobs jobs = new BoundedJobs(50, 4, slowService);
        Thread checkout = new Thread(() -> {
            try {
                for (int id = 1; id <= 1_000; id++) jobs.submit(new Job(id, Job.Kind.EMAIL));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "checkout");
        checkout.start();
        while (!(jobs.queued() == 50 && jobs.produced() == 54 && checkout.getState() == Thread.State.WAITING)) Thread.sleep(1);
        say("O provedor está lento: 4 consumidores ocupados, fila %d/%d, %d de 1.000 entregues.", jobs.queued(), jobs.capacity(), jobs.produced());
        say("O checkout está parado em put(): é o sinal de que o lado de lá não acompanha. Nada cresce sem limite.");
        providerUp.countDown();
        checkout.join();
        jobs.shutdown();
        say("O provedor volta: produzidos %,d, consumidos %,d, pico da fila %d ≤ %d, pool terminado: %s.",
                jobs.produced(), jobs.consumed(), jobs.peakQueue(), jobs.capacity(), jobs.terminated() ? "sim" : "não");
        say("shutdown() põe uma pílula de veneno por consumidor atrás dos itens: ninguém sai com trabalho na fila.");

        section("offer com prazo: recusar em vez de esperar");
        CountDownLatch down = new CountDownLatch(1);
        BoundedJobs mail = new BoundedJobs(50, 4, job -> await(down));
        for (int id = 1; id <= 4; id++) mail.submit(new Job(id, Job.Kind.EMAIL));
        while (mail.queued() > 0) Thread.sleep(1);
        int accepted = 4;
        for (int id = 5; id <= 80; id++) if (mail.trySubmit(new Job(id, Job.Kind.EMAIL), 10)) accepted++;
        say("Provedor fora do ar, 80 e-mails com offer(job, 10 ms): %d aceitos (4 em atendimento + 50 na fila), %d recusados.",
                accepted, mail.refused());
        say("O checkout guarda os recusados para reenviar depois e responde ao cliente na hora.");
        down.countDown();
        mail.shutdown();
        say("Provedor de volta: %d consumidos, 0 perdidos.", mail.consumed());

        section("Simulado: pool de 1.000 threads e fila de 20.000 no pico");
        Result r = PeakSimulator.fixedPool("pool fixo + fila limitada", Peak.ORDERS_PER_SECOND, Peak.POOL_THREADS,
                Peak.QUEUE_CAPACITY, Integer.MAX_VALUE);
        say("Nenhum OutOfMemoryError: pico da fila %,d, memória reservada ~%,d MB (1.000 pilhas + a fila).", r.peakQueue(), r.reservedMb());
        say("Processados %,d de %,d; a fila esvazia %,.1f s depois do fim do pico.", r.done(), r.jobs(), r.drainSeconds());
        say("💥 Mas %,d trabalhos (%d%%) encontram a fila cheia e são desviados: 1.000 threads esperando I/O dão ~1.304 trabalhos/s.",
                r.diverted(), Math.round(100.0 * r.diverted() / r.jobs()));
        say("A fila protege o processo. A vazão continua presa ao número de threads de plataforma que dá para ter.");
    }

    static void scenario4_virtualThreads() throws Exception {
        title("Cenário 4 — Moderno: virtual threads, com o limite num Semaphore");
        section("10.000 e-mails, uma virtual thread cada, provedor com 100 conexões");
        EmailProvider gated = EmailProvider.gated(100);
        report("sem semáforo", VirtualJobs.sendAll(10_000, gated, 0));
        say("💥 Virtual threads tiram o teto de threads, e o gargalo passa para o provedor: 9.900 respostas 429.");
        EmailProvider slow = EmailProvider.slow(100, 2);
        report("Semaphore(100)", VirtualJobs.sendAll(10_000, slow, 100));
        say("Pico de envios simultâneos no provedor: %s 100. Quem não tem permissão espera no acquire(), sem prender thread do SO.",
                slow.peakInFlight() <= 100 ? "≤" : ">");

        section("Simulado: o pico com virtual threads");
        Result free = PeakSimulator.virtualThreads(Peak.ORDERS_PER_SECOND, Peak.EMAIL_CONNECTIONS, false);
        Result limited = PeakSimulator.virtualThreads(Peak.ORDERS_PER_SECOND, Peak.EMAIL_CONNECTIONS, true);
        say("Sem semáforo: pico de %,d virtual threads, 0 recusadas pela JVM, %,d e-mails recusados pelo provedor (429).",
                free.peakVirtualThreads(), free.rejectedByProvider());
        say("Semaphore(1.000): 0 recusados, %,d virtual threads esperando no pico, o último e-mail sai %,.1f s depois do pico.",
                limited.peakQueue(), limited.drainSeconds());
        say("A espera virou uma fila de virtual threads: barata, mas sem limite. Num pico mais longo, ponha um teto nela também.");

        section("Os cinco desenhos no mesmo pico (360.000 trabalhos)");
        Result a = PeakSimulator.threadPerTask(Peak.ORDERS_PER_SECOND, Peak.OS_THREAD_LIMIT);
        Result b = PeakSimulator.fixedPool("fila sem limite", Peak.ORDERS_PER_SECOND, Peak.HOMEMADE_WORKERS, Integer.MAX_VALUE,
                Peak.HEAP_MB * 1024 / Peak.JOB_KB);
        Result c = PeakSimulator.fixedPool("pool fixo + fila limitada", Peak.ORDERS_PER_SECOND, Peak.POOL_THREADS, Peak.QUEUE_CAPACITY,
                Integer.MAX_VALUE);
        say("%-28s %12s %12s", "desenho", "concluídos", "perdidos");
        line("thread por trabalho", a.done(), a.refusedThreads());
        line("fila caseira sem limite", b.done(), a.jobs() - b.done());   // o processo morreu: o resto do pico também se perde
        line("pool fixo + fila limitada", c.done(), c.diverted());
        line("virtual threads sem limite", free.done(), free.rejectedByProvider());
        line("virtual threads + Semaphore", limited.done(), 0);
        say("\"perdidos\": recusados pelo SO, mortos com o processo no OutOfMemoryError (e o resto do pico, com o serviço fora),");
        say("desviados com a fila cheia ou recusados pelo provedor.");
    }

    private static void line(String design, long done, long lost) {
        say("%-28s %,12d %,12d", design, done, lost);
    }

    private static void report(String label, List<Outcome> outcomes) {
        int sent = 0, rejected = 0, virtual = 0;
        for (Outcome o : outcomes) {
            switch (o) {
                case Outcome.Sent s -> { sent++; if (s.virtual()) virtual++; }
                case Outcome.Rejected r -> rejected++;
            }
        }
        say("%-15s → %,d enviados (%,d em virtual thread), %,d recusados", label, sent, virtual, rejected);
    }

    private static void awaitState(Thread t, Thread.State state) throws InterruptedException {
        while (t.getState() != state) Thread.sleep(1);
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
