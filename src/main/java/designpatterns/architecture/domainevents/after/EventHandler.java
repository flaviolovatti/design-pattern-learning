package designpatterns.architecture.domainevents.after;

/** Quem reage a um tipo de evento. Cada handler cuida de uma coisa só. */
@FunctionalInterface
public interface EventHandler<E extends DomainEvent> {

    void handle(E event);
}
