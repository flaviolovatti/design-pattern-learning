package designpatterns.architecture.domainevents.after;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Entrega cada evento aos handlers registrados para o seu tipo. Um handler que falha não impede
 * os outros: a falha volta na lista, para ser tentada de novo, e o pedido continua pago.
 */
public final class EventDispatcher {

    private final Map<Class<?>, List<EventHandler<? extends DomainEvent>>> handlers = new LinkedHashMap<>();

    public <E extends DomainEvent> EventDispatcher on(Class<E> type, EventHandler<E> handler) {
        handlers.computeIfAbsent(type, t -> new ArrayList<>()).add(handler);
        return this;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public List<String> dispatch(List<DomainEvent> events) {
        List<String> failures = new ArrayList<>();
        for (DomainEvent e : events) {
            for (EventHandler h : handlers.getOrDefault(e.getClass(), List.of())) {
                try {
                    h.handle(e);
                } catch (RuntimeException ex) {
                    failures.add(h.getClass().getSimpleName() + " em " + e.orderId() + ": " + ex.getMessage());
                }
            }
        }
        return failures;
    }

    public int handlerCount() {
        return handlers.values().stream().mapToInt(List::size).sum();
    }
}
