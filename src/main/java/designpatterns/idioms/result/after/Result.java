package designpatterns.idioms.result.after;

import java.util.function.Consumer;
import java.util.function.Function;

/**
 * O Either clássico, no Java de antes dos records: ou um valor (sucesso) ou um erro (falha), nunca os dois.
 * map e flatMap só agem no sucesso; a primeira falha atravessa o resto da cadeia sem nenhum try.
 */
public abstract class Result<T, E> {

    private Result() {
    }

    public static <T, E> Result<T, E> success(T value) {
        return new Success<>(value);
    }

    public static <T, E> Result<T, E> failure(E error) {
        return new Failure<>(error);
    }

    public abstract boolean isSuccess();

    public abstract <U> Result<U, E> map(Function<? super T, ? extends U> f);

    public abstract <U> Result<U, E> flatMap(Function<? super T, Result<U, E>> f);

    /** Executa um efeito só se for falha (ex.: liberar uma reserva) e devolve o mesmo Result. */
    public abstract Result<T, E> onFailure(Consumer<? super E> action);

    /** Termina a cadeia: uma função para cada lado. */
    public abstract <R> R fold(Function<? super E, ? extends R> onFailure, Function<? super T, ? extends R> onSuccess);

    public abstract T getOrElse(T other);

    private static final class Success<T, E> extends Result<T, E> {
        private final T value;

        Success(T value) {
            this.value = value;
        }

        @Override public boolean isSuccess() { return true; }

        @Override public <U> Result<U, E> map(Function<? super T, ? extends U> f) { return new Success<>(f.apply(value)); }

        @Override public <U> Result<U, E> flatMap(Function<? super T, Result<U, E>> f) { return f.apply(value); }

        @Override public Result<T, E> onFailure(Consumer<? super E> action) { return this; }

        @Override public <R> R fold(Function<? super E, ? extends R> onFailure, Function<? super T, ? extends R> onSuccess) {
            return onSuccess.apply(value);
        }

        @Override public T getOrElse(T other) { return value; }

        @Override public String toString() { return "Success(" + value + ")"; }
    }

    private static final class Failure<T, E> extends Result<T, E> {
        private final E error;

        Failure(E error) {
            this.error = error;
        }

        @Override public boolean isSuccess() { return false; }

        @Override public <U> Result<U, E> map(Function<? super T, ? extends U> f) { return new Failure<>(error); }

        @Override public <U> Result<U, E> flatMap(Function<? super T, Result<U, E>> f) { return new Failure<>(error); }

        @Override public Result<T, E> onFailure(Consumer<? super E> action) {
            action.accept(error);
            return this;
        }

        @Override public <R> R fold(Function<? super E, ? extends R> onFailure, Function<? super T, ? extends R> onSuccess) {
            return onFailure.apply(error);
        }

        @Override public T getOrElse(T other) { return other; }

        @Override public String toString() { return "Failure(" + error + ")"; }
    }
}
