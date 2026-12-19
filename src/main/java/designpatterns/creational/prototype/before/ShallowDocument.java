package designpatterns.creational.prototype.before;

import java.util.List;
import java.util.Map;

/**
 * ANTES (2): a "otimização" ingênua. Carregar o modelo uma vez e clonar com {@code Cloneable}.
 *
 * <p>{@code super.clone()} copia os campos um a um: os primitivos e as Strings ficam independentes,
 * mas as listas e mapas continuam sendo os <em>mesmos</em> objetos. Editar o escopo de uma proposta
 * altera o modelo e todas as outras propostas já criadas.
 *
 * <p>E {@code Cloneable} é uma interface sem métodos: quem esquece de sobrescrever {@code clone()}
 * recebe {@code CloneNotSupportedException} em runtime. Effective Java, item 13: evite.
 */
public class ShallowDocument implements Cloneable {

    public String title;
    public List<List<String>> sections;     // cada seção: [título, parágrafo...]
    public Map<String, String> styles;

    @Override
    public ShallowDocument clone() {
        try {
            return (ShallowDocument) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }
}
