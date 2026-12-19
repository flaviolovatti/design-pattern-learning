package designpatterns.structural.bridge.after;

import designpatterns.structural.bridge.Data;

import java.util.List;

/**
 * DEPOIS: a abstração. A dimensão "qual relatório". Guarda um {@link Renderer} (a ponte) e descreve
 * o conteúdo em termos das operações dele. As duas hierarquias variam de forma independente:
 * m relatórios + n formatos = m + n classes, e não m × n.
 */
public abstract class Report {

    protected final Renderer renderer;

    protected Report(Renderer renderer) {
        this.renderer = renderer;
    }

    public abstract String render();

    /** Abstração refinada 1. */
    public static final class Sales extends Report {
        public Sales(Renderer r) { super(r); }

        public String render() {
            StringBuilder out = new StringBuilder();
            renderer.heading(out, "Vendas por região");
            renderer.table(out, List.of("região", "valor"),
                    Data.SALES.stream().map(s -> List.of(s.region(), String.valueOf(s.cents() / 100))).toList());
            long total = Data.SALES.stream().mapToLong(Data.Sale::cents).sum();
            renderer.paragraph(out, "Total: " + designpatterns.common.Console.brl(total));
            return out.toString();
        }
    }

    /** Abstração refinada 2. */
    public static final class Inventory extends Report {
        public Inventory(Renderer r) { super(r); }

        public String render() {
            StringBuilder out = new StringBuilder();
            renderer.heading(out, "Estoque");
            renderer.table(out, List.of("sku", "nome", "unidades"),
                    Data.STOCK.stream().map(i -> List.of(i.sku(), i.name(), String.valueOf(i.units()))).toList());
            return out.toString();
        }
    }
}
