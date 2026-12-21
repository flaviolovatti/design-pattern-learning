package designpatterns.architecture.optimisticlock.after;

/** O UPDATE com a versão no WHERE não achou a linha: alguém gravou depois que esta tela carregou. */
public final class OptimisticLockException extends RuntimeException {

    @java.io.Serial
    private static final long serialVersionUID = 1L;

    private final String sku;
    private final long expected;
    private final long actual;

    public OptimisticLockException(String sku, long expected, long actual) {
        super("conflito em " + sku + ": a tela carregou v" + expected + ", o banco está em v" + actual);
        this.sku = sku;
        this.expected = expected;
        this.actual = actual;
    }

    public String sku() {
        return sku;
    }

    public long expected() {
        return expected;
    }

    public long actual() {
        return actual;
    }
}
