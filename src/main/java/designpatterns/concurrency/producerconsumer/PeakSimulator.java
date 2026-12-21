package designpatterns.concurrency.producerconsumer;

import designpatterns.concurrency.producerconsumer.Job.Kind;

import java.util.ArrayDeque;

/**
 * Simula o pico de Black Friday em tempo discreto, de milissegundo em milissegundo, sem threads de verdade.
 * Serve para comparar os desenhos em escala (120.000 pedidos, 360.000 trabalhos) com números que não mudam
 * de uma execução para outra. Cada pedido gera os três trabalhos de {@link Job#of}.
 * Em cada milissegundo: primeiro terminam os trabalhos que venciam, depois chegam os pedidos, depois os livres pegam trabalho.
 */
public final class PeakSimulator {

    private PeakSimulator() {
    }

    private static final int HORIZON_MS = 600_000;

    /** O que cada desenho produziu no pico. Campos que não se aplicam ficam em 0 ou -1. */
    public record Result(String design, long jobs, long done, int peakPlatformThreads, int peakVirtualThreads,
                         long refusedThreads, long diverted, long rejectedByProvider, int peakQueue,
                         long oomAtMs, long lastDoneMs) {

        /** Memória reservada por pilhas de plataforma e pela fila, em MB (estimativa com os números de {@link Peak}). */
        public long reservedMb() {
            return (long) peakPlatformThreads * Peak.STACK_MB + (long) peakQueue * Peak.JOB_KB / 1024;
        }

        /** Segundos depois do fim do pico até o último trabalho terminar. */
        public double drainSeconds() {
            return lastDoneMs < 0 ? -1 : Math.max(0, lastDoneMs - Peak.SECONDS * 1000L) / 1000.0;
        }
    }

    static int arrivals(int t, int ordersPerSecond) {
        return (int) ((long) (t + 1) * ordersPerSecond / 1000 - (long) t * ordersPerSecond / 1000);
    }

    /** Antes (a): uma thread de plataforma nova por trabalho, até o teto do sistema operacional. */
    public static Result threadPerTask(int ordersPerSecond, int osLimit) {
        int[] ends = new int[HORIZON_MS + 2_000];
        int live = 0, peak = 0;
        long jobs = 0, done = 0, refused = 0, last = -1;
        for (int t = 0; t < HORIZON_MS; t++) {
            if (ends[t] > 0) { live -= ends[t]; done += ends[t]; last = t; }
            if (t < Peak.SECONDS * 1000) {
                for (int o = arrivals(t, ordersPerSecond); o > 0; o--) {
                    for (Kind k : Kind.values()) {
                        jobs++;
                        if (live < osLimit) { live++; ends[t + k.latencyMs]++; } else { refused++; }
                    }
                }
            }
            peak = Math.max(peak, live);
            if (t >= Peak.SECONDS * 1000 && live == 0) break;
        }
        return new Result("uma thread por trabalho", jobs, done, peak, 0, refused, 0, 0, 0, -1, last);
    }

    /**
     * Pool fixo de consumidores com uma fila. {@code capacity} = {@link Integer#MAX_VALUE} é a fila sem limite do "antes":
     * ela cresce até o heap acabar ({@code heapJobs} trabalhos). Com capacidade, o trabalho que encontra a fila cheia é desviado.
     */
    public static Result fixedPool(String design, int ordersPerSecond, int workers, int capacity, int heapJobs) {
        int[] ends = new int[HORIZON_MS + 2_000];
        ArrayDeque<Kind> queue = new ArrayDeque<>();
        int free = workers, peakQueue = 0;
        long jobs = 0, done = 0, diverted = 0, oom = -1, last = -1;
        for (int t = 0; t < HORIZON_MS; t++) {
            if (ends[t] > 0) { free += ends[t]; done += ends[t]; last = t; }
            if (t < Peak.SECONDS * 1000) {
                for (int o = arrivals(t, ordersPerSecond); o > 0; o--) {
                    for (Kind k : Kind.values()) {
                        jobs++;
                        if (queue.size() < capacity) queue.add(k); else diverted++;
                    }
                }
            }
            while (free > 0 && !queue.isEmpty()) {
                Kind k = queue.poll();
                free--;
                ends[t + k.latencyMs]++;
            }
            peakQueue = Math.max(peakQueue, queue.size());
            if (queue.size() > heapJobs) { oom = t; break; }
            if (t >= Peak.SECONDS * 1000 && queue.isEmpty() && free == workers) break;
        }
        return new Result(design, jobs, done, workers, 0, 0, diverted, 0, peakQueue, oom, oom >= 0 ? -1 : last);
    }

    /**
     * Moderno: uma virtual thread por trabalho, sem teto de threads. O e-mail passa por um provedor que aceita
     * {@code emailLimit} conexões: sem semáforo o excedente leva recusa (HTTP 429); com semáforo, espera a vez.
     */
    public static Result virtualThreads(int ordersPerSecond, int emailLimit, boolean semaphore) {
        int[] ends = new int[HORIZON_MS + 2_000];
        int[] emailEnds = new int[HORIZON_MS + 2_000];
        int live = 0, emailInFlight = 0, waiting = 0, peak = 0, peakWaiting = 0;
        long jobs = 0, done = 0, rejected = 0, last = -1;
        for (int t = 0; t < HORIZON_MS; t++) {
            if (ends[t] > 0) { live -= ends[t]; done += ends[t]; last = t; }
            if (emailEnds[t] > 0) { emailInFlight -= emailEnds[t]; }
            if (t < Peak.SECONDS * 1000) {
                for (int o = arrivals(t, ordersPerSecond); o > 0; o--) {
                    for (Kind k : Kind.values()) {
                        jobs++;
                        live++;   // a virtual thread nasce na hora, mesmo que vá esperar
                        if (k != Kind.EMAIL) { ends[t + k.latencyMs]++; continue; }
                        if (semaphore) { waiting++; }
                        else if (emailInFlight < emailLimit) { emailInFlight++; ends[t + k.latencyMs]++; emailEnds[t + k.latencyMs]++; }
                        else { rejected++; live--; done++; last = t; }   // o provedor responde 429 na hora
                    }
                }
            }
            while (semaphore && waiting > 0 && emailInFlight < emailLimit) {
                waiting--; emailInFlight++;
                ends[t + Kind.EMAIL.latencyMs]++; emailEnds[t + Kind.EMAIL.latencyMs]++;
            }
            peak = Math.max(peak, live);
            peakWaiting = Math.max(peakWaiting, waiting);
            if (t >= Peak.SECONDS * 1000 && live == 0) break;
        }
        String design = semaphore ? "virtual threads + Semaphore" : "virtual threads sem limite";
        return new Result(design, jobs, done - rejected, 0, peak, 0, 0, rejected, peakWaiting, -1, last);
    }
}
