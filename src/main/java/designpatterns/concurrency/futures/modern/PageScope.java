package designpatterns.concurrency.futures.modern;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.LongSupplier;

/**
 * Concorrência estruturada feita à mão, com o que o Java 21 tem sem preview: um escopo dono das subtarefas.
 * <ul>
 *   <li>a primeira obrigatória que falha cancela (interrompe) todas as irmãs;</li>
 *   <li>a opcional tem prazo e, se estourar, é cancelada e vira {@code Degraded};</li>
 *   <li>{@code close()} cancela o que sobrou e espera: nenhuma subtarefa sobrevive ao bloco.</li>
 * </ul>
 * Com o StructuredTaskScope o mesmo bloco seria {@code new StructuredTaskScope.ShutdownOnFailure()} no JDK 21 (preview,
 * JEP 453) e {@code StructuredTaskScope.open()} no JDK 25, onde a API foi redesenhada (JEP 505) e o ShutdownOnFailure saiu.
 */
public final class PageScope implements AutoCloseable {

    /** A página não pôde ser montada: carrega a causa original, não o cancelamento que ela provocou. */
    public static final class PageFailed extends Exception {
        private static final long serialVersionUID = 1L;

        PageFailed(Throwable cause) {
            super(cause.getMessage(), cause);
        }
    }

    private final ExecutorService executor;
    private final LongSupplier clock;
    private final long timeoutMs;
    private final long deadline;
    private final List<Future<?>> forks = new CopyOnWriteArrayList<>();
    private volatile Throwable failure;

    /**
     * @param executor dono das threads (em produção, {@code Executors.newVirtualThreadPerTaskExecutor()})
     * @param clock    fonte de tempo em ms; o prazo das opcionais conta a partir de agora
     */
    public PageScope(ExecutorService executor, LongSupplier clock, long optionalTimeoutMs) {
        this.executor = executor;
        this.clock = clock;
        this.timeoutMs = optionalTimeoutMs;
        this.deadline = clock.getAsLong() + optionalTimeoutMs;
    }

    /** Obrigatória: se falhar, ninguém mais precisa continuar. */
    public <T> Future<T> forkRequired(Callable<T> task) {
        Future<T> f = executor.submit(() -> {
            try {
                return task.call();
            } catch (Exception e) {
                if (failure == null && !(e instanceof CancellationException)) {
                    failure = e;
                    cancelAll();
                }
                throw e;
            }
        });
        forks.add(f);
        return f;
    }

    public <T> Future<T> fork(Callable<T> task) {
        Future<T> f = executor.submit(task);
        forks.add(f);
        return f;
    }

    public <T> T required(Future<T> f) throws PageFailed, InterruptedException {
        try {
            return f.get();
        } catch (ExecutionException | CancellationException e) {
            throw new PageFailed(failure != null ? failure : e.getCause() != null ? e.getCause() : e);
        }
    }

    public <T> Part<T> optional(Future<T> f) throws InterruptedException {
        try {
            long left = Math.max(0, deadline - clock.getAsLong());
            return new Part.Available<>(f.get(left, TimeUnit.MILLISECONDS));
        } catch (TimeoutException e) {
            f.cancel(true);                                     // estourou o prazo: interrompe, não abandona
            return new Part.Degraded<>("sem resposta em " + timeoutMs + " ms");
        } catch (ExecutionException | CancellationException e) {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            return new Part.Degraded<>(cause.getMessage());
        }
    }

    private void cancelAll() {
        forks.forEach(f -> f.cancel(true));
    }

    /** Fim do bloco: cancela o que sobrou e espera todas as subtarefas terminarem. */
    @Override
    public void close() {
        cancelAll();
        executor.close();
    }
}
