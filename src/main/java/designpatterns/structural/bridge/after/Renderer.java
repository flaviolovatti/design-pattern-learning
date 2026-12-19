package designpatterns.structural.bridge.after;

import java.util.List;

/**
 * DEPOIS: o implementador. A dimensão "formato", com operações primitivas.
 * Os relatórios só falam esta língua: título, parágrafo, tabela. Nunca escrevem {@code <td>} nem vírgula.
 */
public interface Renderer {

    String name();

    void heading(StringBuilder out, String text);

    void paragraph(StringBuilder out, String text);

    void table(StringBuilder out, List<String> headers, List<List<String>> rows);
}
