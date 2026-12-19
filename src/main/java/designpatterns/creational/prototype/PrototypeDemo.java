package designpatterns.creational.prototype;

import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.creational.prototype.after.Document;
import designpatterns.creational.prototype.after.PrototypeRegistry;
import designpatterns.creational.prototype.before.ShallowDocument;
import designpatterns.creational.prototype.before.TemplateLoader;
import designpatterns.creational.prototype.modern.Doc;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Demo do Prototype com modelos de proposta comercial em 4 cenários.
 * Acompanhe a saída junto com docs/creational/09-prototype.html.
 */
public class PrototypeDemo {

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_reload();
        scenario2_shallowClone();
        scenario3_deepCopy();
        scenario4_modern();
    }

    static void scenario1_reload() {
        title("Cenário 1 — Antes: cada proposta lê o modelo do disco");
        TemplateLoader.loads = 0;
        long t = System.nanoTime();
        for (int i = 0; i < 20; i++) TemplateLoader.load().title = "Proposta para cliente " + i;
        say("20 propostas: %d leituras do modelo, %,d ms", TemplateLoader.loads, (System.nanoTime() - t) / 1_000_000);
    }

    static void scenario2_shallowClone() {
        title("Cenário 2 — A otimização ingênua: Cloneable e super.clone()");
        ShallowDocument template = TemplateLoader.load();
        ShallowDocument acme = template.clone();
        ShallowDocument globex = template.clone();
        acme.title = "Proposta Acme";
        acme.sections.get(1).set(1, "200 entregas por mês em SP.");
        acme.styles.put("cor", "#C13838");
        say("Acme mudou o título, o escopo e a cor.");
        say("  título do modelo:  %s   (String: cópia independente)", template.title);
        say("  escopo do modelo:  %s   💥", template.sections.get(1).get(1));
        say("  escopo da Globex:  %s   💥", globex.sections.get(1).get(1));
        say("  cor da Globex:     %s   💥", globex.styles.get("cor"));
        say("  acme.sections == template.sections? %s. A cópia rasa copiou a referência, não a lista.", acme.sections == template.sections);
    }

    static void scenario3_deepCopy() {
        title("Cenário 3 — Depois: copy() profunda e um registro de protótipos");
        TemplateLoader.loads = 0;
        Document base = fromLoaded(TemplateLoader.load());
        PrototypeRegistry registry = new PrototypeRegistry();
        registry.register("proposta-pj", base);
        Document pf = base.copy().title("Proposta pessoa física");
        pf.section("Preço").paragraphs().set(0, "Parcelado em até 10x.");
        registry.register("proposta-pf", pf);
        say("Modelos registrados: %s (o disco foi lido %d vez)", registry.keys(), TemplateLoader.loads);

        long t = System.nanoTime();
        List<Document> made = new ArrayList<>();
        for (int i = 0; i < 20; i++) made.add(registry.create("proposta-pj").title("Proposta cliente " + i));
        say("20 propostas por cópia: %,d ms", (System.nanoTime() - t) / 1_000_000);

        Document acme = registry.create("proposta-pj").title("Proposta Acme");
        acme.section("Escopo").paragraphs().set(0, "200 entregas por mês em SP.");
        acme.styles().put("cor", "#C13838");
        Document globex = registry.create("proposta-pj");
        say("Acme editada:   %s", acme.summary());
        say("Globex intacta: %s", globex.summary());
        say("Cor da Globex: %s. Cada cópia tem as suas listas e o seu mapa.", globex.styles().get("cor"));
        say("Variação PF:    %s", registry.create("proposta-pf").summary());
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: dados imutáveis e compartilhamento estrutural");
        Doc template = new Doc("Proposta comercial", List.of(
                new Doc.Section("Apresentação", List.of("Somos especialistas em logística.")),
                new Doc.Section("Escopo", List.of("Itens a definir.")),
                new Doc.Section("Preço", List.of("A combinar."))),
                Map.of("fonte", "IBM Plex Sans", "cor", "#0E7C78"));
        Doc acme = template.withTitle("Proposta Acme").withSection("Escopo", List.of("200 entregas por mês em SP."));
        say("modelo: %s", template.sections().get(1).paragraphs());
        say("acme:   %s", acme.sections().get(1).paragraphs());
        say("Seção Apresentação é o mesmo objeto nos dois? %s  (reaproveitada, sem cópia)",
                acme.sections().get(0) == template.sections().get(0));
        say("Seção Escopo é o mesmo objeto?                %s (só o que mudou foi criado)",
                acme.sections().get(1) == template.sections().get(1));
        try {
            template.sections().get(0).paragraphs().add("x");
        } catch (UnsupportedOperationException e) {
            say("Tentar alterar o modelo: UnsupportedOperationException. Nada para copiar, nada para vazar.");
        }
    }

    private static Document fromLoaded(ShallowDocument d) {
        List<Document.Section> sections = new ArrayList<>();
        for (List<String> s : d.sections) sections.add(new Document.Section(s.getFirst(), s.subList(1, s.size())));
        return new Document(d.title, sections, d.styles);
    }
}
