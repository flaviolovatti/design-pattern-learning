package designpatterns.behavioral.state.after;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * O contexto: guarda o estado atual e delega. Não tem nenhum if sobre status.
 * Também registra o histórico de transições, coisa que fica fácil quando toda mudança passa por um ponto só.
 */
public final class Order {

    private OrderState state = States.NEW;
    private final List<String> effects = new ArrayList<>();
    private final List<String> transitions = new ArrayList<>();
    private Consumer<String> onTransition = t -> { };

    public void pay(String paymentId) { move("pay", s -> s.pay(this, paymentId)); }
    public void ship(String trackingCode) { move("ship", s -> s.ship(this, trackingCode)); }
    public void deliver() { move("deliver", s -> s.deliver(this)); }
    public void cancel(String reason) { move("cancel", s -> s.cancel(this, reason)); }
    public void requestReturn(String reason) { move("requestReturn", s -> s.requestReturn(this, reason)); }

    private void move(String action, java.util.function.Function<OrderState, OrderState> transition) {
        OrderState from = state;
        state = transition.apply(state);          // se o estado recusar, a exceção sobe e nada muda
        String t = from.name() + " --" + action + "--> " + state.name();
        transitions.add(t);
        onTransition.accept(t);
    }

    void effect(String e) {
        effects.add(e);
    }

    public OrderState state() { return state; }
    public List<String> effects() { return effects; }
    public List<String> transitions() { return transitions; }
    public void onTransition(Consumer<String> listener) { this.onTransition = listener; }
}
