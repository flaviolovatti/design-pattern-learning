package designpatterns.structural.bridge.before;

import designpatterns.structural.bridge.Data;

/**
 * ANTES: duas dimensões que variam (qual relatório × qual formato) resolvidas com uma só hierarquia.
 * Cada combinação é uma subclasse: 2 relatórios × 2 formatos = 4 classes, e o código de formatação
 * se repete em cada uma.
 *
 * <ul>
 *   <li>Formato novo (Markdown) = uma classe por relatório. Relatório novo = uma classe por formato.</li>
 *   <li>Cópias divergem: {@link SalesHtml} escapa HTML; {@link InventoryHtml} esqueceu, e o nome do produto
 *       com {@code <script>} vai cru para a página.</li>
 * </ul>
 */
public final class Reports {

    private Reports() {
    }

    public abstract static class Report {
        public abstract String render();
    }

    public static final class SalesCsv extends Report {
        public String render() {
            StringBuilder sb = new StringBuilder("regiao,valor\n");
            for (Data.Sale s : Data.SALES) sb.append(s.region()).append(',').append(s.cents() / 100).append('\n');
            return sb.toString();
        }
    }

    public static final class SalesHtml extends Report {
        public String render() {
            StringBuilder sb = new StringBuilder("<h1>Vendas</h1><table><tr><th>região</th><th>valor</th></tr>");
            for (Data.Sale s : Data.SALES) sb.append("<tr><td>").append(escape(s.region())).append("</td><td>").append(s.cents() / 100).append("</td></tr>");
            return sb.append("</table>").toString();
        }
    }

    public static final class InventoryCsv extends Report {
        public String render() {
            StringBuilder sb = new StringBuilder("sku,nome,unidades\n");
            for (Data.StockItem i : Data.STOCK) sb.append(i.sku()).append(',').append(i.name()).append(',').append(i.units()).append('\n');
            return sb.toString();
        }
    }

    public static final class InventoryHtml extends Report {
        public String render() {
            StringBuilder sb = new StringBuilder("<h1>Estoque</h1><table><tr><th>sku</th><th>nome</th><th>unidades</th></tr>");
            for (Data.StockItem i : Data.STOCK) sb.append("<tr><td>").append(i.sku()).append("</td><td>").append(i.name()).append("</td><td>").append(i.units()).append("</td></tr>");
            return sb.append("</table>").toString();            // esqueceu o escape
        }
    }

    static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
