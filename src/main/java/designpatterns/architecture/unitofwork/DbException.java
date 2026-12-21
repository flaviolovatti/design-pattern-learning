package designpatterns.architecture.unitofwork;

/** Erro do banco de mentira: chave estrangeira violada, linha inexistente ou falha injetada (timeout). */
public final class DbException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DbException(String message) {
        super(message);
    }
}
