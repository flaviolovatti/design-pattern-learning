package designpatterns.architecture.dto;

import java.util.function.Supplier;

/**
 * Carregamento preguiçoso, como o proxy de um ORM: a consulta só sai na primeira vez que alguém chama get().
 * Quem serializa a entidade chama get() sem saber, e cada campo preguiçoso vira uma ida ao banco.
 */
public final class Lazy<T> implements Supplier<T> {

    private final Supplier<T> loader;
    private T value;
    private boolean loaded;

    private Lazy(Supplier<T> loader) {
        this.loader = loader;
    }

    public static <T> Lazy<T> of(Supplier<T> loader) {
        return new Lazy<>(loader);
    }

    /** Um valor que já está em memória (um pedido recém-criado, por exemplo). */
    public static <T> Lazy<T> loaded(T value) {
        Lazy<T> l = new Lazy<>(() -> value);
        l.get();
        return l;
    }

    @Override
    public T get() {
        if (!loaded) {
            value = loader.get();
            loaded = true;
        }
        return value;
    }
}
