package designpatterns.behavioral.command.modern;

/**
 * MODERNO: o comando como dado puro. Records selados, sem referência ao documento.
 *
 * <p>Separar "o que fazer" (o record) de "como fazer" ({@link Editor#apply}) dá três coisas
 * que o comando-objeto não dá de graça:
 * <ul>
 *   <li>serializar e mandar pela rede (edição colaborativa, ver o 52 do caderno de system design);</li>
 *   <li>gravar num log e reproduzir depois (event sourcing);</li>
 *   <li>calcular o inverso como função pura: {@code inverse(apply(e))}.</li>
 * </ul>
 */
public sealed interface Edit {

    record Insert(int pos, String text) implements Edit { }

    record Delete(int pos, String removed) implements Edit { }

    /** O inverso de cada edição. Exaustivo: um tipo novo de edição não compila sem o seu inverso. */
    static Edit inverse(Edit e) {
        return switch (e) {
            case Insert(int pos, String text) -> new Delete(pos, text);
            case Delete(int pos, String removed) -> new Insert(pos, removed);
        };
    }

    /** Serialização simples em uma linha, para o log. */
    static String encode(Edit e) {
        return switch (e) {
            case Insert(int pos, String text) -> "I|" + pos + "|" + text;
            case Delete(int pos, String removed) -> "D|" + pos + "|" + removed;
        };
    }

    static Edit decode(String line) {
        String[] p = line.split("\\|", 3);
        int pos = Integer.parseInt(p[1]);
        return p[0].equals("I") ? new Insert(pos, p[2]) : new Delete(pos, p[2]);
    }
}
