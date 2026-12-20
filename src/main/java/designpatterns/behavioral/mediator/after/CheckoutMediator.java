package designpatterns.behavioral.mediator.after;

/**
 * DEPOIS: a única coisa que um componente conhece. Quando o usuário mexe nele, ele avisa o mediador
 * e não sabe quem mais vai reagir.
 *
 * <p>É uma interface funcional: no teste de um componente, o mediador pode ser uma lambda que anota
 * as chamadas (cenário 3 da demo).
 */
@FunctionalInterface
public interface CheckoutMediator {
    void changed(Object source);
}
