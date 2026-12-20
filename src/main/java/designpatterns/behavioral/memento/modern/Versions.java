package designpatterns.behavioral.memento.modern;

import java.util.ArrayList;
import java.util.List;

/**
 * O histórico com cotações imutáveis: uma lista de (rótulo, cotação). Restaurar é só pegar a cotação
 * de volta; não há cópia na ida nem na volta.
 */
public final class Versions {

    public record Version(String label, Quote quote) {
    }

    private final List<Version> versions = new ArrayList<>();

    public Quote save(String label, Quote q) {
        versions.add(new Version(label, q));
        return q;
    }

    public Quote get(String label) {
        return versions.stream().filter(v -> v.label().equals(label)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("não há versão " + label)).quote();
    }

    public List<Version> all() {
        return List.copyOf(versions);
    }
}
