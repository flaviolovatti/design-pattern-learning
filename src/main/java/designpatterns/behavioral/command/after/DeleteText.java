package designpatterns.behavioral.command.after;

import designpatterns.behavioral.command.Document;

/** Para desfazer um delete, o comando precisa lembrar o que apagou. Ele descobre isso ao executar. */
public final class DeleteText implements Command {

    private final Document doc;
    private final int pos;
    private final int len;
    private String removed;

    public DeleteText(Document doc, int pos, int len) {
        this.doc = doc;
        this.pos = pos;
        this.len = len;
    }

    @Override public void execute() { removed = doc.delete(pos, len); }
    @Override public void undo() { doc.insert(pos, removed); }
    @Override public String label() { return "Apagar " + len + " caractere(s)"; }
}
