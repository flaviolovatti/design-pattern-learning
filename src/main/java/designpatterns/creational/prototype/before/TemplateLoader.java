package designpatterns.creational.prototype.before;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ANTES (1): cada proposta comercial nasce lendo e interpretando o modelo do disco.
 * Ler um .docx de 2 MB, resolver estilos e montar as seções leva ~120 ms. Para 20 propostas, 2,4 s.
 */
public final class TemplateLoader {

    public static int loads;

    private TemplateLoader() {
    }

    public static ShallowDocument load() {
        loads++;
        try {
            Thread.sleep(120);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        ShallowDocument d = new ShallowDocument();
        d.title = "Proposta comercial";
        d.sections = new ArrayList<>(List.of(
                new ArrayList<>(List.of("Apresentação", "Somos especialistas em logística.")),
                new ArrayList<>(List.of("Escopo", "Itens a definir.")),
                new ArrayList<>(List.of("Preço", "A combinar."))));
        d.styles = new HashMap<>(Map.of("fonte", "IBM Plex Sans", "cor", "#0E7C78"));
        return d;
    }
}
