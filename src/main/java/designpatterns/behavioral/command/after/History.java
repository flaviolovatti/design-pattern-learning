package designpatterns.behavioral.command.after;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * O invocador (invoker): executa comandos e mantém as pilhas de undo e redo.
 * Não sabe o que cada comando faz; só chama execute e undo.
 */
public final class History {

    private final Deque<Command> undo = new ArrayDeque<>();
    private final Deque<Command> redo = new ArrayDeque<>();
    private final int limit;
    private boolean sealed = false;

    public History(int limit) {
        this.limit = limit;
    }

    public void execute(Command c) {
        c.execute();
        redo.clear();                         // uma ação nova invalida o futuro desfeito
        Command top = undo.peek();
        Command merged = !sealed && top != null ? top.mergeWith(c) : null;
        sealed = false;
        if (merged != null) {
            undo.pop();
            undo.push(merged);
        } else {
            undo.push(c);
            if (undo.size() > limit) undo.removeLast();
        }
    }

    public boolean undo() {
        Command c = undo.poll();
        if (c == null) return false;
        c.undo();
        redo.push(c);
        return true;
    }

    public boolean redo() {
        Command c = redo.poll();
        if (c == null) return false;
        c.execute();
        undo.push(c);
        return true;
    }

    /** Fecha o grupo atual: o próximo comando não será combinado com o anterior (ex.: o cursor se moveu). */
    public void seal() {
        sealed = true;
    }

    public List<String> undoLabels() {
        return undo.stream().map(Command::label).toList();
    }

    public List<String> redoLabels() {
        return redo.stream().map(Command::label).toList();
    }
}
