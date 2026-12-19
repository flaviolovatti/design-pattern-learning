package designpatterns.creational.singleton.modern;

import java.util.function.Supplier;

/**
 * MODERNO (1): o valor preguiçoso e único como objeto, não como classe.
 * Qualquer coisa vira "criada uma vez, na primeira vez que alguém precisar", sem um {@code getInstance()} estático.
 * (O JDK está ganhando isso nativamente: {@code StableValue}/{@code LazyConstant}, ainda em preview.)
 */
public final class Lazy<T> implements Supplier<T> {

    private final Supplier<? extends T> factory;
    private volatile T value;

    private Lazy(Supplier<? extends T> factory) {
        this.factory = factory;
    }

    public static <T> Lazy<T> of(Supplier<? extends T> factory) {
        return new Lazy<>(factory);
    }

    @Override
    public T get() {
        T v = value;
        if (v == null) {
            synchronized (this) {
                v = value;
                if (v == null) value = v = factory.get();
            }
        }
        return v;
    }
}
