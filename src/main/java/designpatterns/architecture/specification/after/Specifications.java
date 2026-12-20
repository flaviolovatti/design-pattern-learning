package designpatterns.architecture.specification.after;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** As especificações compostas (o Composite do 13) e a folha genérica a partir de um predicado. */
public final class Specifications {

    private Specifications() {
    }

    public static <T> Specification<T> leaf(String description, Predicate<T> test) {
        return new Specification<>() {
            public boolean isSatisfiedBy(T c) {
                return test.test(c);
            }

            public String describe() {
                return description;
            }
        };
    }

    record And<T>(Specification<T> left, Specification<T> right) implements Specification<T> {
        public boolean isSatisfiedBy(T c) {
            return left.isSatisfiedBy(c) && right.isSatisfiedBy(c);
        }

        public String describe() {
            return left.describe() + " e " + right.describe();
        }

        public List<String> unmet(T c) {
            List<String> out = new ArrayList<>(left.unmet(c));
            out.addAll(right.unmet(c));
            return out;
        }
    }

    record Or<T>(Specification<T> left, Specification<T> right) implements Specification<T> {
        public boolean isSatisfiedBy(T c) {
            return left.isSatisfiedBy(c) || right.isSatisfiedBy(c);
        }

        public String describe() {
            return "(" + left.describe() + ") ou (" + right.describe() + ")";
        }

        /** Nenhuma alternativa serviu: diz o que faltou em cada uma. */
        public List<String> unmet(T c) {
            if (isSatisfiedBy(c)) {
                return List.of();
            }
            List<String> out = new ArrayList<>();
            out.addAll(left.unmet(c));
            out.addAll(right.unmet(c));
            return out;
        }
    }

    record Not<T>(Specification<T> inner) implements Specification<T> {
        public boolean isSatisfiedBy(T c) {
            return !inner.isSatisfiedBy(c);
        }

        public String describe() {
            return "não " + inner.describe();
        }
    }

    /** Dá nome a uma composição; o que faltou sai prefixado pelo nome ("arrependimento: ..."). */
    record Named<T>(String name, Specification<T> inner) implements Specification<T> {
        public boolean isSatisfiedBy(T c) {
            return inner.isSatisfiedBy(c);
        }

        public String describe() {
            return name;
        }

        public List<String> unmet(T c) {
            List<String> inside = inner.unmet(c);
            return inside.isEmpty() ? List.of() : List.of(name + ": " + String.join(", ", inside));
        }
    }
}
