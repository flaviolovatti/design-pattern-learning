package designpatterns.architecture.specification.after;

import java.util.List;

/**
 * Uma regra de negócio com nome, que responde se um candidato a satisfaz.
 * Combina com and, or e not, e sabe dizer o que faltou (unmet), para a mensagem ao cliente.
 */
public interface Specification<T> {

    boolean isSatisfiedBy(T candidate);

    /** Texto da regra, como aparece para o cliente e no log. */
    String describe();

    /** As partes da regra que o candidato não atende; vazio se ele atende. */
    default List<String> unmet(T candidate) {
        return isSatisfiedBy(candidate) ? List.of() : List.of(describe());
    }

    default Specification<T> and(Specification<T> other) {
        return new Specifications.And<>(this, other);
    }

    default Specification<T> or(Specification<T> other) {
        return new Specifications.Or<>(this, other);
    }

    default Specification<T> not() {
        return new Specifications.Not<>(this);
    }

    default Specification<T> named(String name) {
        return new Specifications.Named<>(name, this);
    }
}
