package designpatterns.architecture.pipes.after;

/**
 * Um filtro: recebe um item, devolve o item transformado, ou recusa com {@code ctx.reject(motivo)}.
 * Não sabe quem vem antes nem quem vem depois; só conhece o tipo que entra e o que sai.
 */
public interface Filter<I, O> {

    String name();

    /** Devolve a saída, ou {@code ctx.reject(...)} (que devolve null) para tirar o item do fluxo. */
    O process(I input, Context ctx);
}
