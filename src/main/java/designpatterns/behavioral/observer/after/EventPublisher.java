package designpatterns.behavioral.observer.after;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.function.BiConsumer;

/**
 * O sujeito (subject). Mantém a lista de observadores e os notifica.
 *
 * <p>Três decisões que toda implementação real precisa tomar, e que esta deixa explícitas:
 * <ol>
 *   <li><b>Isolamento de falhas</b>: um observador que lança exceção não impede os outros.
 *       O erro vai para um {@code errorHandler} (log, métrica, DLQ).</li>
 *   <li><b>Síncrono ou assíncrono</b>: com um {@link ExecutorService}, {@code publish} retorna na hora,
 *       mas a ordem e o "já aconteceu quando publish retornou" deixam de valer.</li>
 *   <li><b>Concorrência</b>: {@link CopyOnWriteArrayList} permite assinar ou cancelar durante uma notificação
 *       sem {@code ConcurrentModificationException}. Barato porque assinaturas são raras e publicações frequentes.</li>
 * </ol>
 */
public final class EventPublisher<E> {

    private record Entry<E>(String name, Listener<E> listener) {
    }

    private final List<Entry<E>> listeners = new CopyOnWriteArrayList<>();
    private final ExecutorService executor;                 // null = síncrono
    private final BiConsumer<String, Exception> errorHandler;

    private EventPublisher(ExecutorService executor, BiConsumer<String, Exception> errorHandler) {
        this.executor = executor;
        this.errorHandler = errorHandler;
    }

    public static <E> EventPublisher<E> sync(BiConsumer<String, Exception> errorHandler) {
        return new EventPublisher<>(null, errorHandler);
    }

    public static <E> EventPublisher<E> async(ExecutorService executor, BiConsumer<String, Exception> errorHandler) {
        return new EventPublisher<>(executor, errorHandler);
    }

    public Subscription subscribe(String name, Listener<E> listener) {
        Entry<E> entry = new Entry<>(name, listener);
        listeners.add(entry);
        return () -> listeners.remove(entry);
    }

    public void publish(E event) {
        for (Entry<E> e : listeners) {
            if (executor == null) {
                deliver(e, event);
            } else {
                executor.submit(() -> deliver(e, event));
            }
        }
    }

    public int listenerCount() {
        return listeners.size();
    }

    public List<String> listenerNames() {
        List<String> names = new ArrayList<>();
        listeners.forEach(e -> names.add(e.name()));
        return names;
    }

    private void deliver(Entry<E> e, E event) {
        try {
            e.listener().on(event);
        } catch (Exception ex) {
            errorHandler.accept(e.name(), ex);
        }
    }
}
