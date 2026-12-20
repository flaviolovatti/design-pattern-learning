package designpatterns.behavioral.interpreter;

/** Erro na regra, com a coluna (a partir de 1) onde o problema começa. */
public class RuleSyntaxException extends RuntimeException {

    private final int column;

    public RuleSyntaxException(String message, int column) {
        super("coluna " + column + ": " + message);
        this.column = column;
    }

    public int column() {
        return column;
    }

    /** A regra com um ^ embaixo da coluna do erro. */
    public String pointer(String source) {
        return source + "\n" + " ".repeat(column - 1) + "^";
    }
}
