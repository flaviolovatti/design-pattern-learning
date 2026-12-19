package designpatterns.creational.prototype.modern;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * MODERNO: com dados imutáveis, o Prototype quase desaparece. "Copiar" o modelo é só usar a mesma referência,
 * porque ninguém consegue alterá-la. "Editar" cria um valor novo que reaproveita tudo o que não mudou
 * (compartilhamento estrutural, como nas coleções persistentes de Clojure, Scala e Vavr).
 */
public record Doc(String title, List<Section> sections, Map<String, String> styles) {

    public record Section(String heading, List<String> paragraphs) {
        public Section {
            paragraphs = List.copyOf(paragraphs);
        }
    }

    public Doc {
        sections = List.copyOf(sections);
        styles = Map.copyOf(styles);
    }

    public Doc withTitle(String t) {
        return new Doc(t, sections, styles);     // sections e styles: as mesmas instâncias, com segurança
    }

    /** Troca uma seção. As outras seções do novo documento são as mesmas instâncias do original. */
    public Doc withSection(String heading, List<String> paragraphs) {
        List<Section> next = new ArrayList<>(sections.size());
        for (Section s : sections) next.add(s.heading().equals(heading) ? new Section(heading, paragraphs) : s);
        return new Doc(title, next, styles);
    }
}
