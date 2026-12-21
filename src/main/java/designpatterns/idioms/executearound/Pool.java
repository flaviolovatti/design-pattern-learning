package designpatterns.idioms.executearound;

/**
 * Pool de conexões com limite fixo, como o HikariCP com maximumPoolSize = 10.
 * Conta o que importa para a demo: conexões abertas agora, recusas por pool esgotado,
 * commits, rollbacks e os COMMITs implícitos que o driver faz quando a conexão fecha com transação aberta.
 */
public final class Pool {

    private final Store store;
    private final int max;
    private int open;
    private int refused;
    int commits;
    int rollbacks;
    int implicitCommits;

    public Pool(Store store, int max) {
        this.store = store;
        this.max = max;
    }

    public Conn acquire() {
        if (open == max) {
            refused++;
            throw new IllegalStateException("pool esgotado: " + open + " de " + max + " conexões em uso");
        }
        open++;
        return new Conn(this, store);
    }

    void released() {
        open--;
    }

    public int open() { return open; }
    public int max() { return max; }
    public int refused() { return refused; }
    public int commits() { return commits; }
    public int rollbacks() { return rollbacks; }
    public int implicitCommits() { return implicitCommits; }
    public Store store() { return store; }
}
