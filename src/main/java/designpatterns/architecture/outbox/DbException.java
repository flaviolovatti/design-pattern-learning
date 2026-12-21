package designpatterns.architecture.outbox;

/** Uma escrita recusada pelo banco: a transação inteira tem que voltar. */
public final class DbException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public DbException(String message) {
        super(message);
    }
}
