package designpatterns.concurrency.futures;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.BooleanSupplier;

/**
 * Relógio simulado para a demo dar os mesmos números toda vez. As threads são de verdade; só o tempo é de mentira.
 *
 * <p>Cada thread que participa (a página e cada chamada submetida a um {@link SimPool}) fica "rodando" ou
 * "bloqueada no relógio" (em {@link #sleep} ou num {@link #await}). O tempo só anda quando todas estão bloqueadas,
 * e anda direto para o próximo instante em que alguém acorda. Assim 120 ms simulados duram microssegundos reais,
 * e a ordem dos eventos não depende do escalonador do sistema operacional.
 */
public final class SimClock {

    /** Para {@link #sleep}: uma chamada que nunca responde. */
    public static final long FOREVER = Long.MAX_VALUE;

    private static final ThreadLocal<Boolean> TASK = ThreadLocal.withInitial(() -> false);

    private final ReentrantLock lock = new ReentrantLock();
    private final Condition changed = lock.newCondition();
    private final List<Waiter> waiters = new ArrayList<>();
    private final List<Timer> timers = new ArrayList<>();
    /** Threads interrompidas que ainda não acordaram: não contam como bloqueadas. */
    private final Set<Thread> kicked = new HashSet<>();
    private long now;
    private int participants;
    private int tasks;

    private record Waiter(Thread thread, BooleanSupplier ready, long wakeAt, boolean taskSleepingForever) { }

    private record Timer(long at, Runnable action) { }

    public long now() {
        lock.lock();
        try {
            return now;
        } finally {
            lock.unlock();
        }
    }

    // ---------- participantes ----------

    /** Registra um participante. Chamado por quem submete a tarefa, antes de ela começar. */
    public void enter(boolean task) {
        lock.lock();
        try {
            participants++;
            if (task) {
                tasks++;
            }
        } finally {
            lock.unlock();
        }
    }

    public void exit(boolean task) {
        lock.lock();
        try {
            participants--;
            if (task) {
                tasks--;
            }
            advanceIfAllBlocked();
            changed.signalAll();
        } finally {
            lock.unlock();
        }
    }

    static void markTaskThread(boolean task) {
        TASK.set(task);
    }

    /**
     * Interrompe uma thread avisando o relógio antes: até ela acordar e sair da espera, o tempo não anda.
     * Sem isso, entre o interrupt() e o acordar, ela pareceria bloqueada e o relógio pularia à frente.
     */
    public void interrupt(Thread thread) {
        lock.lock();
        try {
            kicked.add(thread);
        } finally {
            lock.unlock();
        }
        thread.interrupt();
    }

    /** Acorda quem espera uma condição que acabou de mudar (um futuro completou, por exemplo). */
    public void signal() {
        lock.lock();
        try {
            changed.signalAll();
        } finally {
            lock.unlock();
        }
    }

    // ---------- esperas ----------

    /** Dorme {@code ms} de tempo simulado ({@link #FOREVER}: nunca acorda sozinho). */
    public void sleep(long ms) throws InterruptedException {
        lock.lock();
        try {
            long wake = ms == FOREVER ? FOREVER : now + ms;
            await(() -> now >= wake, wake, ms == FOREVER && TASK.get());
        } finally {
            lock.unlock();
        }
    }

    /** Espera a condição ficar verdadeira ou o prazo absoluto chegar. Devolve se a condição ficou verdadeira. */
    public boolean awaitUntil(BooleanSupplier condition, long deadline) throws InterruptedException {
        lock.lock();
        try {
            await(() -> condition.getAsBoolean() || now >= deadline, deadline, false);
            return condition.getAsBoolean();
        } finally {
            lock.unlock();
        }
    }

    /** Espera um CompletableFuture com prazo de tempo simulado. Devolve se ele completou. */
    public boolean join(CompletableFuture<?> f, long timeoutMs) throws InterruptedException {
        f.whenComplete((v, e) -> signal());
        return awaitUntil(f::isDone, now() + timeoutMs);
    }

    /** Espera até não sobrar tarefa rodando, ou só sobrarem tarefas que nunca vão acordar. */
    public void drain() throws InterruptedException {
        lock.lock();
        try {
            await(() -> tasks == stuckTasks(), FOREVER, false);
        } finally {
            lock.unlock();
        }
    }

    public int stuckTasks() {
        lock.lock();
        try {
            int n = 0;
            for (Waiter w : waiters) {
                if (w.taskSleepingForever()) {
                    n++;
                }
            }
            return n;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Completa {@code f} com {@code value} se ele não completar em {@code ms} de tempo simulado.
     * É o {@code f.completeOnTimeout(value, ms, MILLISECONDS)} do JDK, que usa o relógio real e por isso não serve aqui.
     */
    public <T> CompletableFuture<T> completeOnTimeout(CompletableFuture<T> f, T value, long ms) {
        lock.lock();
        try {
            timers.add(new Timer(now + ms, () -> f.complete(value)));
        } finally {
            lock.unlock();
        }
        return f;
    }

    private void await(BooleanSupplier ready, long wakeAt, boolean taskSleepingForever) throws InterruptedException {
        Waiter w = new Waiter(Thread.currentThread(), ready, wakeAt, taskSleepingForever);
        waiters.add(w);
        try {
            while (!ready.getAsBoolean()) {
                advanceIfAllBlocked();
                if (ready.getAsBoolean()) {
                    break;
                }
                changed.await();
            }
        } finally {
            waiters.remove(w);
            kicked.remove(w.thread());
        }
    }

    /** Se todos os participantes estão bloqueados, leva o relógio ao próximo instante em que alguém acorda. */
    private void advanceIfAllBlocked() {
        while (participants > 0) {
            int blocked = 0;
            long next = FOREVER;
            for (Waiter w : waiters) {
                if (!w.ready().getAsBoolean() && !kicked.contains(w.thread())) {
                    blocked++;
                    next = Math.min(next, w.wakeAt());
                }
            }
            if (blocked < participants) {
                return;
            }
            for (Timer t : timers) {
                next = Math.min(next, t.at());
            }
            if (next == FOREVER || next < now) {
                return;   // ninguém vai acordar sozinho: travou
            }
            now = next;
            List<Runnable> due = new ArrayList<>();
            for (Iterator<Timer> it = timers.iterator(); it.hasNext(); ) {
                Timer t = it.next();
                if (t.at() <= now) {
                    due.add(t.action());
                    it.remove();
                }
            }
            due.forEach(Runnable::run);
            changed.signalAll();
        }
    }
}
