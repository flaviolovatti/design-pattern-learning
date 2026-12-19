package designpatterns.structural.bridge;

import static designpatterns.common.Console.say;
import static designpatterns.common.Console.section;
import static designpatterns.common.Console.title;

import designpatterns.structural.bridge.after.Renderer;
import designpatterns.structural.bridge.after.Renderers;
import designpatterns.structural.bridge.after.Report;
import designpatterns.structural.bridge.before.Reports;
import designpatterns.structural.bridge.modern.Blocks;

import java.util.List;
import java.util.Locale;

/**
 * Demo do Bridge com relatórios em vários formatos, em 4 cenários.
 * Acompanhe a saída junto com docs/structural/15-bridge.html.
 */
public class BridgeDemo {

    public static void main(String[] args) {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        scenario1_before();
        scenario2_after();
        scenario3_growth();
        scenario4_modern();
    }

    static void scenario1_before() {
        title("Cenário 1 — Antes: uma subclasse por (relatório × formato)");
        say("Classes: SalesCsv, SalesHtml, InventoryCsv, InventoryHtml");
        say("InventoryHtml.render():");
        say("  %s", new Reports.InventoryHtml().render());
        say("💥 <script> foi cru para a página: o escape existia em SalesHtml e não foi copiado para InventoryHtml.");
    }

    static void scenario2_after() {
        title("Cenário 2 — Depois: relatório e formato em hierarquias separadas, ligados por composição");
        for (Renderer r : List.of(new Renderers.Html(), new Renderers.Csv())) {
            say("Inventory + %s:", r.name());
            new Report.Inventory(r).render().lines().forEach(l -> say("  %s", l));
        }
        say("O escape vive em Renderers.Html e vale para todos os relatórios. Não há o que esquecer de copiar.");

        section("Formato novo: Markdown. Um arquivo, e os dois relatórios já funcionam");
        new Report.Sales(new Renderers.Markdown()).render().lines().forEach(l -> say("  %s", l));
    }

    static void scenario3_growth() {
        title("Cenário 3 — Quantas classes conforme o sistema cresce");
        say("  %-26s %-14s %s", "relatórios × formatos", "herança (m×n)", "bridge (m+n)");
        int[][] sizes = {{2, 2}, {2, 3}, {5, 3}, {8, 4}, {12, 5}};
        for (int[] s : sizes) say("  %-26s %-14d %d", s[0] + " × " + s[1], s[0] * s[1], s[0] + s[1]);
        say("E o formato pode ser escolhido em runtime (o usuário clica em \"exportar como\"), o que a herança não permite.");
    }

    static void scenario4_modern() {
        title("Cenário 4 — Moderno: blocos selados como representação intermediária");
        List<Blocks.Block> doc = Blocks.inventory();
        say("O relatório devolve dados: %s", doc.stream().map(b -> b.getClass().getSimpleName()).toList());
        say("Markdown:");
        Blocks.MARKDOWN.apply(doc).lines().forEach(l -> say("  %s", l));
        say("Texto puro (formato novo = uma função):");
        Blocks.PLAIN.apply(doc).lines().forEach(l -> say("  %s", l));
        say("Testar o relatório = comparar a lista de blocos, sem parsear HTML nem CSV.");
    }
}
