package designpatterns.architecture.optimisticlock.after;

import designpatterns.architecture.optimisticlock.Row;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * Merge de três vias, campo a campo, como o git faz com linhas. Base é o que a tela carregou; mine é o
 * que a pessoa editou; theirs é o que está no banco agora. Se só um lado mexeu num campo, vale esse lado.
 * Se os dois mexeram e chegaram a valores diferentes, é um conflito de verdade e uma pessoa decide.
 */
public final class ThreeWayMerge {

    public record Outcome(Row merged, List<String> conflicts) { }

    private record Field(String label, Function<Row, Object> get) { }

    private static final List<Field> FIELDS = List.of(
            new Field("nome", Row::name),
            new Field("descrição", Row::description),
            new Field("preço", Row::priceCents),
            new Field("estoque", Row::stock));

    private ThreeWayMerge() {
    }

    public static Outcome merge(Row base, Row mine, Row theirs) {
        Row merged = theirs;   // parte do que está no banco, já com a versão atual
        List<String> conflicts = new ArrayList<>();
        for (Field f : FIELDS) {
            Object b = f.get().apply(base);
            Object m = f.get().apply(mine);
            Object t = f.get().apply(theirs);
            boolean iChanged = !Objects.equals(m, b);
            boolean theyChanged = !Objects.equals(t, b);
            if (iChanged && theyChanged && !Objects.equals(m, t)) {
                conflicts.add(f.label());
            } else if (iChanged) {
                merged = take(merged, mine, f.label());
            }
        }
        return new Outcome(merged, conflicts);
    }

    private static Row take(Row into, Row from, String field) {
        return switch (field) {
            case "nome" -> into.withName(from.name());
            case "descrição" -> into.withDescription(from.description());
            case "preço" -> into.withPrice(from.priceCents());
            case "estoque" -> into.withStock(from.stock());
            default -> throw new IllegalArgumentException(field);
        };
    }
}
