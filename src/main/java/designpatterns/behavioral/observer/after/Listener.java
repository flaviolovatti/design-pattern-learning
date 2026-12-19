package designpatterns.behavioral.observer.after;

/** O observador. Uma interface funcional: dá para assinar com uma lambda. */
@FunctionalInterface
public interface Listener<E> {
    void on(E event) throws Exception;
}
