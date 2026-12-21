package designpatterns.idioms.nullobject.after;

/** Métricas com a versão que não faz nada, para testes e ferramentas de linha de comando. */
public interface Metrics {

    void increment();

    int closed();

    Metrics NOOP = new Metrics() {
        @Override public void increment() { }
        @Override public int closed() { return 0; }
    };

    final class Counter implements Metrics {
        private int closed;

        @Override public void increment() { closed++; }
        @Override public int closed() { return closed; }
    }
}
