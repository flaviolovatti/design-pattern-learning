package designpatterns.structural.composite.after;

/**
 * DEPOIS: o componente. Produto e kit respondem às mesmas perguntas, e quem pergunta
 * não precisa saber se está falando com uma folha ou com uma árvore inteira.
 */
public interface CartItem {

    String name();

    long cents();

    double kg();

    int units();

    /** Desenha a subárvore, para a demo e para o "ver detalhes do kit" da tela. */
    void render(StringBuilder out, String indent);
}
