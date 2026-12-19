package designpatterns.behavioral.observer.modern;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Um barramento tipado: assina-se por classe de evento, e o handler já recebe o tipo certo, sem cast.
 * É o formato de {@code @EventListener} do Spring e do {@code EventBus} do Guava, sem reflexão.
 */
public final class EventBus<B> {

    private final Map<Class<? extends B>, List<Consumer<? super B>>> handlers = new ConcurrentHashMap<>();

    public <E extends B> AutoCloseable on(Class<E> type, Consumer<? super E> handler) {
        Consumer<? super B> adapter = event -> handler.accept(type.cast(event));
        handlers.computeIfAbsent(type, t -> new CopyOnWriteArrayList<>()).add(adapter);
        return () -> handlers.get(type).remove(adapter);
    }

    /** Assina todos os eventos da família, por exemplo para auditoria. */
    public AutoCloseable onAny(Class<B> base, Consumer<? super B> handler) {
        return on(base, handler);
    }

    public void publish(B event) {
        handlers.forEach((type, list) -> {
            if (type.isInstance(event)) list.forEach(h -> h.accept(event));
        });
    }
}
