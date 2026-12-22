package designpatterns.ui.store.after;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** A ideia do Flux: uma função pura (estado, ação) → estado novo, e um único lugar onde o estado vive. */
public final class Store<S, A> {

    // <region after>
    @FunctionalInterface
    public interface Reducer<S, A> {
        S reduce(S estado, A acao);
    }

    private final Reducer<S, A> reducer;
    private final List<Consumer<S>> inscritos = new ArrayList<>();
    private S estado;

    public Store(S inicial, Reducer<S, A> reducer) {
        this.estado = inicial;
        this.reducer = reducer;
    }

    public S estado() {
        return estado;
    }

    public void inscrever(Consumer<S> c) {
        inscritos.add(c);
    }

    public void despachar(A acao) {
        estado = reducer.reduce(estado, acao);        // a única linha que altera o estado
        inscritos.forEach(c -> c.accept(estado));
    }
    // </region>
}
