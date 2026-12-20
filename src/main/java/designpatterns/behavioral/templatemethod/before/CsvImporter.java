package designpatterns.behavioral.templatemethod.before;

import designpatterns.behavioral.templatemethod.Catalog;
import designpatterns.behavioral.templatemethod.Feed;
import designpatterns.behavioral.templatemethod.ImportReport;
import designpatterns.behavioral.templatemethod.Prices;
import designpatterns.behavioral.templatemethod.Product;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * ANTES: o importador de CSV, com o algoritmo inteiro escrito à mão.
 *
 * <p>Este é o importador "bom": recebeu todas as correções dos incidentes. O problema é que o algoritmo
 * (pular, interpretar, normalizar, validar, deduplicar, gravar) está colado no formato. Para um formato
 * novo, o caminho natural é copiar este arquivo e trocar o parse. Veja {@link JsonLinesImporter}.
 */
public class CsvImporter {

    public ImportReport importFeed(Feed feed, Catalog catalog) {
        List<String> rejected = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        int read = 0;
        int imported = 0;
        boolean header = true;
        for (String line : feed.content().lines().toList()) {
            if (header) {
                header = false;
                continue;
            }
            if (line.isBlank() || line.startsWith("#")) continue;
            read++;
            String[] f = line.split(";", -1);
            if (f.length != 3) {
                rejected.add("linha " + read + ": esperava 3 colunas, veio " + f.length);
                continue;
            }
            // Correção de abril (nome com espaços duplos quebrando a busca).
            String sku = f[0].trim().toUpperCase();
            String name = f[1].trim().replaceAll("\\s+", " ");
            long price = Prices.decimalToCents(f[2]);
            if (name.isEmpty()) {
                rejected.add(sku + ": nome vazio");
                continue;
            }
            // Correção de março (incidente do produto vendido por preço negativo).
            if (price <= 0) {
                rejected.add(sku + ": preço deve ser maior que zero");
                continue;
            }
            // Correção de maio (o mesmo SKU duas vezes no arquivo virava duas linhas na loja).
            if (!seen.add(sku)) {
                rejected.add(sku + ": duplicado no arquivo");
                continue;
            }
            catalog.save(new Product(sku, name, price));
            imported++;
        }
        return new ImportReport(feed.supplier(), read, imported, rejected);
    }
}
