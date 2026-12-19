package designpatterns.behavioral.command.after;

import designpatterns.behavioral.command.Document;

/** Guarda só o delta: posição e texto. Desfazer é apagar o mesmo trecho. */
public final class InsertText implements Command {

    private final Document doc;
    private final int pos;
    private final String text;

    public InsertText(Document doc, int pos, String text) {
        this.doc = doc;
        this.pos = pos;
        this.text = text;
    }

    @Override public void execute() { doc.insert(pos, text); }
    @Override public void undo() { doc.delete(pos, text.length()); }
    @Override public String label() { return "Digitar \"" + text + "\""; }

    /** Digitação contínua (logo depois do trecho anterior, sem espaço no meio) vira um comando só. */
    @Override
    public Command mergeWith(Command next) {
        if (next instanceof InsertText n && n.pos == pos + text.length() && !text.endsWith(" ")) {
            return new InsertText(doc, pos, text + n.text);
        }
        return null;
    }

    public int pos() { return pos; }
    public String text() { return text; }
}
