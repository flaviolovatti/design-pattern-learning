package designpatterns.behavioral.command.after;

/**
 * DEPOIS: a operação vira objeto. Sabe se executar, se desfazer e se descrever.
 *
 * <p>{@link #mergeWith} é o detalhe que separa um editor de brinquedo de um real:
 * digitar "olá" são três inserções, mas o Ctrl+Z desfaz a palavra inteira.
 */
public interface Command {

    void execute();

    void undo();

    String label();

    /** Tenta absorver o próximo comando. Devolve o comando combinado, ou null se não dá para combinar. */
    default Command mergeWith(Command next) {
        return null;
    }
}
