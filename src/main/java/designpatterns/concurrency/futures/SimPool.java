package designpatterns.concurrency.futures;

import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;
import java.util.concurrent.RunnableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Um ExecutorService de verdade (threads de plataforma ou virtuais) que avisa o {@link SimClock} de cada tarefa,
 * e cujos {@code Future.get} esperam em tempo simulado. Para o código que o usa, é um executor como outro qualquer:
 * em produção ele seria {@code Executors.newFixedThreadPool(4)} ou {@code Executors.newVirtualThreadPerTaskExecutor()}.
 */
public final class SimPool extends AbstractExecutorService {

    private final SimClock clock;
    private final ExecutorService delegate;
    private final AtomicInteger running = new AtomicInteger();

    private SimPool(SimClock clock, ExecutorService delegate) {
        this.clock = clock;
        this.delegate = delegate;
    }

    /** Threads de plataforma, uma por tarefa enquanto houver tarefa (o "pool de 4" da página). */
    public static SimPool platform(SimClock clock) {
        return new SimPool(clock, Executors.newCachedThreadPool(r -> {
            Thread t = new Thread(r);
            t.setDaemon(true);
            return t;
        }));
    }

    /** Uma thread virtual por tarefa. */
    public static SimPool virtual(SimClock clock) {
        return new SimPool(clock, Executors.newVirtualThreadPerTaskExecutor());
    }

    @Override
    public void execute(Runnable command) {
        clock.enter(true);              // registrada já na submissão: o relógio não anda antes de ela começar
        running.incrementAndGet();
        delegate.execute(() -> {
            SimClock.markTaskThread(true);
            try {
                command.run();
            } finally {
                SimClock.markTaskThread(false);
                running.decrementAndGet();
                clock.exit(true);
            }
        });
    }

    @Override
    protected <T> RunnableFuture<T> newTaskFor(Callable<T> callable) {
        return new ClockTask<>(callable);
    }

    @Override
    protected <T> RunnableFuture<T> newTaskFor(Runnable runnable, T value) {
        return new ClockTask<>(() -> {
            runnable.run();
            return value;
        });
    }

    /** Um FutureTask cujo get() espera no relógio simulado. */
    private final class ClockTask<T> extends FutureTask<T> {
        ClockTask(Callable<T> callable) {
            super(callable);
        }

        private volatile Thread runner;

        @Override
        public void run() {
            runner = Thread.currentThread();
            try {
                super.run();
            } finally {
                runner = null;
            }
        }

        /** cancel(true) interrompe pelo relógio, para o tempo não andar antes de a tarefa acordar. */
        @Override
        public boolean cancel(boolean mayInterruptIfRunning) {
            Thread t = runner;
            boolean cancelled = super.cancel(false);
            if (cancelled && mayInterruptIfRunning && t != null) {
                clock.interrupt(t);
            }
            return cancelled;
        }

        @Override
        protected void done() {
            clock.signal();
        }

        @Override
        public T get() throws InterruptedException, ExecutionException {
            clock.awaitUntil(this::isDone, SimClock.FOREVER);
            return super.get();
        }

        @Override
        public T get(long timeout, TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException {
            if (!clock.awaitUntil(this::isDone, clock.now() + unit.toMillis(timeout))) {
                throw new TimeoutException();
            }
            return super.get();
        }
    }

    @Override
    public void shutdown() {
        delegate.shutdown();
    }

    @Override
    public List<Runnable> shutdownNow() {
        return delegate.shutdownNow();
    }

    @Override
    public boolean isShutdown() {
        return delegate.isShutdown();
    }

    @Override
    public boolean isTerminated() {
        return delegate.isTerminated();
    }

    @Override
    public boolean awaitTermination(long timeout, TimeUnit unit) throws InterruptedException {
        return delegate.awaitTermination(timeout, unit);
    }

    /** Como o close() do ExecutorService: espera as tarefas terminarem, só que em tempo simulado. */
    @Override
    public void close() {
        shutdown();
        try {
            clock.awaitUntil(() -> running.get() == 0, SimClock.FOREVER);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        delegate.close();
    }
}
