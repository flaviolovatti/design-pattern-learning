package designpatterns.behavioral.command.modern;

import java.util.ArrayList;
import java.util.List;

/** Texto imutável + log de edições. Undo é aplicar o inverso; o log é a fonte da verdade. */
public final class Editor {

    private String text = "";
    private final List<Edit> log = new ArrayList<>();
    private final List<Edit> undone = new ArrayList<>();

    public static String apply(String text, Edit e) {
        return switch (e) {
            case Edit.Insert(int pos, String s) -> text.substring(0, pos) + s + text.substring(pos);
            case Edit.Delete(int pos, String removed) -> {
                if (!text.startsWith(removed, pos)) throw new IllegalStateException("conflito: o texto mudou");
                yield text.substring(0, pos) + text.substring(pos + removed.length());
            }
        };
    }

    public void perform(Edit e) {
        text = apply(text, e);
        log.add(e);
        undone.clear();
    }

    public void undo() {
        if (log.isEmpty()) return;
        Edit last = log.removeLast();
        text = apply(text, Edit.inverse(last));
        undone.add(last);
    }

    public void redo() {
        if (undone.isEmpty()) return;
        Edit e = undone.removeLast();
        text = apply(text, e);
        log.add(e);
    }

    public String text() {
        return text;
    }

    public List<Edit> log() {
        return List.copyOf(log);
    }
}
