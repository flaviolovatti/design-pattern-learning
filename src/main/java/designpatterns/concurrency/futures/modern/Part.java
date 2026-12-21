package designpatterns.concurrency.futures.modern;

/** Uma parte opcional da página: veio, ou não veio e diz por quê. */
public sealed interface Part<T> {

    record Available<T>(T value) implements Part<T> { }

    record Degraded<T>(String reason) implements Part<T> { }
}
