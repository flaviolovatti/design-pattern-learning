package designpatterns.idioms.result.after;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Acumula problemas em vez de parar no primeiro: o formulário volta com todos de uma vez.
 * É a variante "Validation" do Either: a falha carrega uma lista.
 */
public final class Validation {

    private final List<String> problems = new ArrayList<>();

    public Validation check(boolean ok, String problem) {
        if (!ok) {
            problems.add(problem);
        }
        return this;
    }

    public <T> Result<T, List<String>> toResult(Supplier<T> value) {
        return problems.isEmpty() ? Result.success(value.get()) : Result.failure(List.copyOf(problems));
    }
}
