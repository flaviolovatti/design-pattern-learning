package designpatterns.behavioral.observer.after;

/**
 * Devolvida por {@code subscribe}. Fechar a assinatura remove o observador.
 * Ser {@link AutoCloseable} permite usar try-with-resources e evita o "lapsed listener":
 * o observador esquecido que nunca é removido e vaza memória.
 */
@FunctionalInterface
public interface Subscription extends AutoCloseable {
    @Override
    void close();
}
