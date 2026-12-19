package designpatterns.behavioral.command.after;

import java.util.List;

/**
 * Vários comandos como um só (Command + Composite). Desfaz na ordem inversa.
 * Útil para "substituir tudo", para gravar macros e para colar texto com formatação.
 */
public final class MacroCommand implements Command {

    private final String label;
    private final List<Command> steps;

    public MacroCommand(String label, List<Command> steps) {
        this.label = label;
        this.steps = List.copyOf(steps);
    }

    @Override
    public void execute() {
        steps.forEach(Command::execute);
    }

    @Override
    public void undo() {
        for (int i = steps.size() - 1; i >= 0; i--) steps.get(i).undo();
    }

    @Override public String label() { return label + " (" + steps.size() + " passos)"; }
}
