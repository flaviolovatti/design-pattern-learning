package designpatterns.behavioral.command;

/**
 * O receptor (receiver): o documento que os comandos alteram. Só sabe inserir e apagar.
 * Não sabe nada de undo, botões ou atalhos.
 */
public final class Document {

    private final StringBuilder text = new StringBuilder();

    public void insert(int pos, String s) {
        text.insert(pos, s);
    }

    /** Apaga {@code len} caracteres a partir de {@code pos} e devolve o que apagou. */
    public String delete(int pos, int len) {
        String removed = text.substring(pos, pos + len);
        text.delete(pos, pos + len);
        return removed;
    }

    public int length() {
        return text.length();
    }

    public String text() {
        return text.toString();
    }

    @Override
    public String toString() {
        return "\"" + text + "\"";
    }
}
