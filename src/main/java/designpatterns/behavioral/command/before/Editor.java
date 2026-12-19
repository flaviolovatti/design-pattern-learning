package designpatterns.behavioral.command.before;

import designpatterns.behavioral.command.Document;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * ANTES: botões e atalhos chamam o documento direto. Para ter undo, a saída foi
 * guardar uma cópia inteira do texto antes de cada alteração.
 *
 * <ul>
 *   <li>Memória: cada tecla guarda o documento todo. 1.000 teclas num texto de 10 KB = ~10 MB.</li>
 *   <li>Sem redo, sem macro, sem "desfazer a palavra inteira": a operação não existe como objeto,
 *       então não há o que repetir, agrupar ou nomear ("Desfazer digitação").</li>
 *   <li>Toolbar, atalho e menu duplicam a lógica de chamar {@code saveSnapshot()} antes de mexer.</li>
 * </ul>
 */
public class Editor {

    private final Document doc = new Document();
    private final Deque<String> snapshots = new ArrayDeque<>();

    public void type(String s) {
        saveSnapshot();
        doc.insert(doc.length(), s);
    }

    public void backspace(int n) {
        saveSnapshot();
        doc.delete(doc.length() - n, n);
    }

    public void undo() {
        if (snapshots.isEmpty()) return;
        String previous = snapshots.pop();
        doc.delete(0, doc.length());
        doc.insert(0, previous);
    }

    private void saveSnapshot() {
        snapshots.push(doc.text());
    }

    /** Quantos caracteres estão guardados só para poder desfazer. */
    public long undoMemoryChars() {
        return snapshots.stream().mapToLong(String::length).sum();
    }

    public Document doc() {
        return doc;
    }
}
