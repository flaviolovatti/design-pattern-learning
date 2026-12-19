package designpatterns.creational.prototype.after;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * DEPOIS: o protótipo sabe se copiar por inteiro. {@link #copy()} é uma cópia profunda feita
 * por construtor de cópia, sem {@code Cloneable}.
 *
 * <p>A regra de ouro: tudo que é mutável é copiado; o que é imutável (String, records) pode ser compartilhado.
 * O risco permanente: um campo novo adicionado à classe e esquecido no construtor de cópia.
 * Por isso a cópia mora aqui, ao lado dos campos, e é coberta por teste.
 */
public final class Document {

    public static final class Section {
        String heading;
        final List<String> paragraphs;

        public Section(String heading, List<String> paragraphs) {
            this.heading = heading;
            this.paragraphs = new ArrayList<>(paragraphs);
        }

        Section(Section other) {
            this(other.heading, other.paragraphs);   // a lista é copiada no construtor principal
        }

        public String heading() { return heading; }
        public List<String> paragraphs() { return paragraphs; }
    }

    private String title;
    private final List<Section> sections;
    private final Map<String, String> styles;

    public Document(String title, List<Section> sections, Map<String, String> styles) {
        this.title = title;
        this.sections = new ArrayList<>(sections);
        this.styles = new LinkedHashMap<>(styles);
    }

    private Document(Document other) {
        this.title = other.title;
        this.sections = new ArrayList<>();
        for (Section s : other.sections) this.sections.add(new Section(s));
        this.styles = new LinkedHashMap<>(other.styles);
    }

    public Document copy() {
        return new Document(this);
    }

    public Document title(String t) { this.title = t; return this; }

    public Section section(String heading) {
        return sections.stream().filter(s -> s.heading.equals(heading)).findFirst().orElseThrow();
    }

    public Map<String, String> styles() { return styles; }
    public String title() { return title; }

    public String summary() {
        return title + " | " + sections.stream().map(s -> s.heading + ": " + String.join(" ", s.paragraphs)).toList();
    }
}
