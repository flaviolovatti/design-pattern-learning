package designpatterns.behavioral.templatemethod.before;

import designpatterns.behavioral.templatemethod.Catalog;
import designpatterns.behavioral.templatemethod.Feed;
import designpatterns.behavioral.templatemethod.ImportReport;
import designpatterns.behavioral.templatemethod.Prices;
import designpatterns.behavioral.templatemethod.Product;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ANTES: o importador de JSON Lines, copiado do {@link CsvImporter} em fevereiro.
 *
 * <p>As correções de março, abril e maio foram feitas no CSV, por quem atendeu cada incidente,
 * e ninguém lembrou desta cópia. O resultado:
 * <ul>
 *   <li>preço zero ou negativo entra no catálogo (o teclado vai para a loja de graça);</li>
 *   <li>o SKU repetido vira duas linhas;</li>
 *   <li>o nome entra com espaços sobrando e o SKU em minúsculas, e a busca não encontra.</li>
 * </ul>
 * O compilador não tem como avisar: são duas classes sem relação, que só se parecem.
 */
public class JsonLinesImporter {

    private static final Pattern LINE =
            Pattern.compile("\\{\"sku\":\"([^\"]*)\",\"nome\":\"([^\"]*)\",\"preco\":(-?[0-9.]+)}");

    public ImportReport importFeed(Feed feed, Catalog catalog) {
        List<String> rejected = new ArrayList<>();
        int read = 0;
        int imported = 0;
        for (String line : feed.content().lines().toList()) {
            if (line.isBlank()) continue;
            read++;
            Matcher m = LINE.matcher(line.trim());
            if (!m.matches()) {
                rejected.add("linha " + read + ": JSON fora do formato esperado");
                continue;
            }
            // Nenhuma normalização, validação ou deduplicação: a cópia é anterior a todas elas.
            catalog.save(new Product(m.group(1), m.group(2), Prices.decimalToCents(m.group(3))));
            imported++;
        }
        return new ImportReport(feed.supplier(), read, imported, rejected);
    }
}
