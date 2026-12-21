package designpatterns.architecture.pipes.after;

import java.util.ArrayList;
import java.util.List;

/** A saída de rejeitados (dead letter): cada linha recusada, com o número, a etapa e o motivo. */
public final class Rejects {

    public record Reject(int lineNo, String stage, String reason) { }

    private final List<Reject> all = new ArrayList<>();

    public void add(Reject r) {
        all.add(r);
    }

    public List<Reject> all() {
        return List.copyOf(all);
    }

    public int size() {
        return all.size();
    }
}
